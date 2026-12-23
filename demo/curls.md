# Ready-to-Run Verification Curls (PowerShell)

## Seeded Test Accounts & Tasks
- **User A**: `usera@example.com` / `Password@123` (`user_id = 180`) — owns Task `id = 1`
- **User B**: `userb@example.com` / `Password@123` (`user_id = 181`) — owns Task `id = 2`

---

## 0. Open Endpoints (No Token Required)
```powershell
curl.exe -i http://localhost:8081/actuator/health
```

## 1. Login as User A & User B (RS256 JWT, 15-min expiry, `sub` = user id)
```powershell
$tokenA = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"email":"usera@example.com","password":"Password@123"}').accessToken
$tokenB = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"email":"userb@example.com","password":"Password@123"}').accessToken
```

## 2. Valid Token via nginx (`localhost:8080/api/tasks/1` -> `200 OK`)
```powershell
curl.exe -i -H "Authorization: Bearer $tokenA" http://localhost:8080/api/tasks/1
```

## 3. Missing Token (`401 Unauthorized` with JSON body)
```powershell
curl.exe -i http://localhost:8080/api/tasks/1
```

## 4. Expired Token (`401 Unauthorized` with JSON body)
```powershell
$expiredToken = (Get-Content demo/expired_token.txt -Raw).Trim()
curl.exe -i -H "Authorization: Bearer $expiredToken" http://localhost:8080/api/tasks/1
```

## 5. Wrong-Issuer Token (`401 Unauthorized` with JSON body)
```powershell
$wrongIssuerToken = (Get-Content demo/wrong_issuer_token.txt -Raw).Trim()
curl.exe -i -H "Authorization: Bearer $wrongIssuerToken" http://localhost:8080/api/tasks/1
```

## 6. Ownership Check (`User A` tries to update/delete `User B`'s Task 2 -> `403 Forbidden` JSON)
```powershell
curl.exe -i -X PATCH -H "Authorization: Bearer $tokenA" -H "Content-Type: application/json" -d '{\"title\":\"Hacked\"}' http://localhost:8080/api/tasks/2
curl.exe -i -X DELETE -H "Authorization: Bearer $tokenA" http://localhost:8080/api/tasks/2
```

## 7. Rate Limit in nginx (`5 req/s`, burst=10 -> `429 Too Many Requests` JSON)
```powershell
python demo/rate_limit_test.py --count 30 --workers 20
```

## 8. Idempotent Task Creation (Sequential + Parallel -> same taskId; different body -> `422`)
```powershell
python demo/idempotency_concurrency_test.py --assigned-by 180 --assigned-to 181
```
Or via curl:
```powershell
$key = [guid]::NewGuid().ToString()
curl.exe -i -X POST http://localhost:8080/api/tasks -H "Authorization: Bearer $tokenA" -H "Content-Type: application/json" -H "Idempotency-Key: $key" -d '{\"title\":\"Demo Task\",\"description\":\"Idempotent\",\"dueDate\":\"2027-01-15\",\"assignedBy\":180,\"assignedTo\":181,\"priority\":\"HIGH\",\"status\":\"NOT_STARTED\"}'
```

## 9. Cursor Pagination (`GET /api/tasks?limit=20&after=<cursor>`, optional `status=`)
```powershell
curl.exe -i -H "Authorization: Bearer $tokenA" "http://localhost:8080/api/tasks?limit=2"
curl.exe -i -H "Authorization: Bearer $tokenA" "http://localhost:8080/api/tasks?status=NOT_STARTED&limit=2"
```
Concurrent write test (creates 50 tasks, pages with `limit=10` while adding more):
```powershell
python demo/cursor_pagination_test.py --assigned-by 180 --assigned-to 181 --count 50 --limit 10
```

## 10. Async Outbox Email Jobs & Dead Letter Queue (DLQ)
```powershell
# 1) Break the mock email provider
curl.exe -i -X POST "http://localhost:8081/mock/config?failureRate=1&delayMs=100"

# 2) Create a task (returns 201 immediately; worker retries with 2^attempts backoff until DEAD after 5 attempts)
$dlqKey = [guid]::NewGuid().ToString()
curl.exe -i -X POST http://localhost:8081/api/tasks -H "Authorization: Bearer $tokenA" -H "Content-Type: application/json" -H "Idempotency-Key: $dlqKey" -d '{\"title\":\"DLQ Test Task\",\"description\":\"Testing retries\",\"dueDate\":\"2027-01-15\",\"assignedBy\":180,\"assignedTo\":181,\"priority\":\"HIGH\",\"status\":\"NOT_STARTED\"}'

# 3) After ~35s (2s + 4s + 8s + 16s + retries), list DEAD jobs:
curl.exe -i -H "Authorization: Bearer $tokenA" "http://localhost:8080/api/admin/jobs?status=DEAD"

# 4) Fix mock email provider and retry the dead job (replace <JOB_ID>):
curl.exe -i -X POST "http://localhost:8081/mock/config?failureRate=0&delayMs=100"
curl.exe -i -X POST -H "Authorization: Bearer $tokenA" "http://localhost:8080/api/admin/jobs/<JOB_ID>/retry"
```
