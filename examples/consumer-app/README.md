[README.ko.md](README.ko.md)

# Consumer App

This app is a standalone consumer example that resolves `ratelimiter-spring-boot-starter` from `mavenLocal()`.

## Prerequisites

- Java 17+
- Publish the starter locally from the repository root first
- For Redis verification, run `redis-server` on `localhost:6379`

## Verification Flow

From the repository root:

```bash
./gradlew publishToMavenLocal
./gradlew -p examples/consumer-app test
./gradlew -p examples/consumer-app bootRun
```

You can also run the example directly from its own directory after the starter has been published locally:

```bash
cd examples/consumer-app
./gradlew test
./gradlew bootRun
```

## Automated Coverage

- local backend endpoint: `/api/local/messages`
- `200, 200, 429` for the same `X-User-Id`
- separate bucket behavior for a different `X-User-Id`
- built-in `429` response body and `Retry-After` header

## Manual Smoke Tests

The app runs on port `8081`.

### Local Backend

```bash
curl -i -H 'X-User-Id: local-user-1' http://localhost:8081/api/local/messages
curl -i -H 'X-User-Id: local-user-1' http://localhost:8081/api/local/messages
curl -i -H 'X-User-Id: local-user-1' http://localhost:8081/api/local/messages
curl -i -H 'X-User-Id: local-user-2' http://localhost:8081/api/local/messages
```

Expected result:

- first and second requests: `200 OK`
- third request: `429 Too Many Requests` with `Retry-After` header and JSON body
- request with a different `X-User-Id`: `200 OK`

### Redis Backend

Start Redis first:

```bash
redis-server --port 6379
```

Then call the Redis-backed endpoint:

```bash
curl -i -H 'X-User-Id: redis-user-1' http://localhost:8081/api/redis/messages
curl -i -H 'X-User-Id: redis-user-1' http://localhost:8081/api/redis/messages
curl -i -H 'X-User-Id: redis-user-1' http://localhost:8081/api/redis/messages
```

Expected result:

- first and second requests: `200 OK`
- third request: `429 Too Many Requests` with `Retry-After` header and JSON body

Restart the app before the refill window expires and call the same endpoint again to verify that the Redis-backed rate limit state is preserved.

Additional check:

- `/api/local/messages` should continue to work even if Redis is unavailable
- `/api/redis/messages` may fail if Redis is unavailable
