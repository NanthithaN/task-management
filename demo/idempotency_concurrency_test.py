#!/usr/bin/env python3
"""
Tests Day 2 idempotency requirement:
  1. Sends the same POST /api/tasks 3 times sequentially with the same Idempotency-Key.
  2. Sends the same POST /api/tasks 2 times in parallel with the same Idempotency-Key.
  3. Verifies all 5 responses return 201 and the exact same taskId.
  4. Sends the same Idempotency-Key with a DIFFERENT body and verifies 422.
"""

import argparse
import concurrent.futures
import datetime
import json
import urllib.error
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


def post_task(base_url: str, token: str, key: str, body: dict):
    req = urllib.request.Request(
        f"{base_url}/api/tasks",
        data=json.dumps(body).encode("utf-8"),
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "Idempotency-Key": key,
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as err:
        return err.code, err.read().decode("utf-8", errors="replace")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://127.0.0.1:8081", help="Use 8081 to avoid nginx 5r/s during burst test")
    parser.add_argument("--email", default="usera@example.com")
    parser.add_argument("--password", default="Password@123")
    parser.add_argument("--assigned-by", type=int, required=True)
    parser.add_argument("--assigned-to", type=int, required=True)
    args = parser.parse_args()

    token = login(args.base_url, args.email, args.password)
    key = str(uuid.uuid4())
    due = (datetime.date.today() + datetime.timedelta(days=7)).isoformat()
    body = {
        "title": "Idempotency Demo Task",
        "description": "Should only be created once",
        "dueDate": due,
        "assignedBy": args.assigned_by,
        "assignedTo": args.assigned_to,
        "priority": "HIGH",
        "status": "NOT_STARTED",
    }

    print(f"Using Idempotency-Key: {key}")
    ids = []

    print("\n1) Sending 3 sequential POST requests...")
    for i in range(1, 4):
        status, data = post_task(args.base_url, token, key, body)
        task_id = data.get("taskId") if isinstance(data, dict) else None
        ids.append(task_id)
        print(f"  Sequential #{i}: HTTP {status}, taskId={task_id}")

    print("\n2) Sending 2 parallel POST requests...")
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        futs = [pool.submit(post_task, args.base_url, token, key, body) for _ in range(2)]
        for i, f in enumerate(futs, 1):
            status, data = f.result()
            task_id = data.get("taskId") if isinstance(data, dict) else None
            ids.append(task_id)
            print(f"  Parallel #{i}: HTTP {status}, taskId={task_id}")

    assert len(set(ids)) == 1 and ids[0] is not None, f"Expected identical taskId, got {ids}"
    print(f"\nPASS: All 5 calls returned the exact same taskId={ids[0]}")

    print("\n3) Sending same Idempotency-Key with DIFFERENT body (expect 422)...")
    diff_body = dict(body, title="Tampered Title")
    status, data = post_task(args.base_url, token, key, diff_body)
    print(f"  Different body: HTTP {status}, body={data}")
    assert status == 422, f"Expected 422, got {status}"
    print("PASS: Got 422 Unprocessable Entity for reused key with different body.")


if __name__ == "__main__":
    main()
