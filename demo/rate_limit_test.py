#!/usr/bin/env python3
"""
Burst/concurrency rate-limit checker for nginx (localhost:8080/api/tasks/1).
Uses only Python standard library.

Usage:
  python demo/rate_limit_test.py
  python demo/rate_limit_test.py --count 40 --workers 20 --url http://localhost:8080/api/tasks/1
"""

import argparse
import concurrent.futures
import json
import sys
import time
import urllib.error
import urllib.request
from collections import Counter


def login(base_url: str, email: str, password: str) -> str:
    payload = json.dumps({"email": email, "password": password}).encode("utf-8")
    req = urllib.request.Request(
        f"{base_url}/api/auth/login",
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=10) as resp:
        data = json.loads(resp.read().decode("utf-8"))
        return data["accessToken"]


def send_one(url: str, token: str):
    req = urllib.request.Request(
        url,
        headers={"Authorization": f"Bearer {token}"},
        method="GET",
    )
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.status, resp.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as err:
        return err.code, err.read().decode("utf-8", errors="replace")
    except Exception as exc:
        return -1, str(exc)


def main():
    parser = argparse.ArgumentParser(description="Test nginx rate limiting on /api/")
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--url", default="http://localhost:8080/api/tasks/1")
    parser.add_argument("--email", default="usera@example.com")
    parser.add_argument("--password", default="Password@123")
    parser.add_argument("--token", default=None, help="Optional pre-fetched JWT")
    parser.add_argument("--count", type=int, default=6, help="Total requests to send")
    parser.add_argument("--workers", type=int, default=5, help="Concurrent worker threads")
    args = parser.parse_args()

    token = args.token
    if not token:
        print(f"Logging in as {args.email} ...")
        token = login(args.base_url, args.email, args.password)

    print(f"Sending {args.count} concurrent requests ({args.workers} workers) to {args.url} ...")
    start = time.time()
    counts = Counter()
    sample_429 = None

    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = [pool.submit(send_one, args.url, token) for _ in range(args.count)]
        for f in concurrent.futures.as_completed(futures):
            status, body = f.result()
            counts[status] += 1
            if status == 429 and sample_429 is None:
                sample_429 = body

    elapsed = time.time() - start
    print(f"\nCompleted {args.count} requests in {elapsed:.2f}s")
    print("Status counts:")
    for status, cnt in sorted(counts.items()):
        print(f"  HTTP {status}: {cnt}")

    if sample_429 is not None:
        print(f"\nSample 429 JSON body: {sample_429}")
    else:
        print("\nWARNING: No 429 responses received. Try increasing --count (e.g. 40).")
        sys.exit(1)


if __name__ == "__main__":
    main()
