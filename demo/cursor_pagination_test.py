#!/usr/bin/env python3
"""
Tests Day 2 cursor pagination under concurrent writes:
  1. Creates 50 tasks (configurable via --count) via POST /api/tasks.
  2. Pages through GET /api/tasks?limit=10&after=<cursor> while creating
     new tasks concurrently in a background thread.
  3. Verifies zero duplicate task IDs appear across pages.
"""

import argparse
import concurrent.futures
import datetime
import json
import urllib.request
import uuid


def login(base_url: str, email: str, password: str) -> str:
    payload = json.dumps({"email": email, "password": password}).encode("utf-8")
    req = urllib.request.Request(
        f"{base_url}/api/auth/login",
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8"))["accessToken"]


def create_task(base_url: str, token: str, title: str, assigned_by: int, assigned_to: int) -> int:
    due = (datetime.date.today() + datetime.timedelta(days=7)).isoformat()
    payload = json.dumps({
        "title": title,
        "description": "Cursor pagination test",
        "dueDate": due,
        "assignedBy": assigned_by,
        "assignedTo": assigned_to,
        "priority": "LOW",
        "status": "NOT_STARTED",
    }).encode("utf-8")
    req = urllib.request.Request(
        f"{base_url}/api/tasks",
        data=payload,
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "Idempotency-Key": str(uuid.uuid4()),
        },
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8"))["taskId"]


def fetch_page(base_url: str, token: str, limit: int, after: str | None, status: str | None):
    params = [f"limit={limit}"]
    if after is not None:
        params.append(f"after={after}")
    if status:
        params.append(f"status={status}")
    url = f"{base_url}/api/tasks?" + "&".join(params)
    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {token}"})
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8"))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://127.0.0.1:8081")
    parser.add_argument("--email", default="usera@example.com")
    parser.add_argument("--password", default="Password@123")
    parser.add_argument("--assigned-by", type=int, required=True)
    parser.add_argument("--assigned-to", type=int, required=True)
    parser.add_argument("--count", type=int, default=50)
    parser.add_argument("--limit", type=int, default=10)
    parser.add_argument("--status", default=None)
    args = parser.parse_args()

    token = login(args.base_url, args.email, args.password)

    print(f"Creating {args.count} tasks...")
    for i in range(1, args.count + 1):
        create_task(args.base_url, token, f"Cursor Task {i}", args.assigned_by, args.assigned_to)

    print(f"Paging through with limit={args.limit} while creating 5 more tasks concurrently...")
    seen = []
    after = None
    page_num = 0

    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        writer_futs = [
            pool.submit(create_task, args.base_url, token, f"Concurrent Task {j}", args.assigned_by, args.assigned_to)
            for j in range(1, 6)
        ]

        while True:
            page_num += 1
            data = fetch_page(args.base_url, token, args.limit, after, args.status)
            items = data.get("items", [])
            ids = [item["taskId"] for item in items]
            seen.extend(ids)
            after = data.get("nextCursor")
            print(f"  Page {page_num}: {len(ids)} items, first={ids[0] if ids else None}, last={ids[-1] if ids else None}, nextCursor={after}")
            if after is None:
                break

        created_concurrent = [f.result() for f in writer_futs]
        print(f"Concurrently created task IDs: {created_concurrent}")

    dupes = len(seen) - len(set(seen))
    print(f"\nTotal items seen across {page_num} pages: {len(seen)} (unique: {len(set(seen))}, duplicates: {dupes})")
    assert dupes == 0, f"Found {dupes} duplicate task IDs!"
    print("PASS: Zero duplicate tasks while paging under concurrent writes.")


if __name__ == "__main__":
    main()
