# Consumer App

이 앱은 `mavenLocal()`에서 `ratelimiter-spring-boot-starter`를 받아 사용하는 독립 소비 예제입니다.

## 전제 조건

- Java 17+
- 저장소 루트에서 starter를 먼저 로컬 배포
- Redis 검증 시 `redis-server`가 `localhost:6379`에서 실행 중

## 검증 순서

저장소 루트에서 실행:

```bash
./gradlew publishToMavenLocal
./gradlew -p examples/consumer-app test
./gradlew -p examples/consumer-app bootRun
```

starter를 먼저 로컬에 배포한 뒤에는 예제 앱 디렉터리에서 직접 실행할 수도 있습니다.

```bash
cd examples/consumer-app
./gradlew test
./gradlew bootRun
```

## 자동 검증 범위

- local backend 엔드포인트: `/api/local/messages`
- 같은 `X-User-Id`에 대한 `200, 200, 429`
- 다른 `X-User-Id`에 대한 별도 bucket 처리
- starter 기본 `429` 응답 body와 `Retry-After` 헤더

## 수동 스모크 테스트

앱은 `8081` 포트에서 실행됩니다.

### Local Backend

```bash
curl -i -H 'X-User-Id: local-user-1' http://localhost:8081/api/local/messages
curl -i -H 'X-User-Id: local-user-1' http://localhost:8081/api/local/messages
curl -i -H 'X-User-Id: local-user-1' http://localhost:8081/api/local/messages
curl -i -H 'X-User-Id: local-user-2' http://localhost:8081/api/local/messages
```

기대 결과:

- 첫 번째, 두 번째 요청: `200 OK`
- 세 번째 요청: `Retry-After` 헤더와 JSON body를 포함한 `429 Too Many Requests`
- 다른 `X-User-Id` 요청: `200 OK`

### Redis Backend

먼저 Redis를 실행합니다.

```bash
redis-server --port 6379
```

그 다음 Redis 엔드포인트를 호출합니다.

```bash
curl -i -H 'X-User-Id: redis-user-1' http://localhost:8081/api/redis/messages
curl -i -H 'X-User-Id: redis-user-1' http://localhost:8081/api/redis/messages
curl -i -H 'X-User-Id: redis-user-1' http://localhost:8081/api/redis/messages
```

기대 결과:

- 첫 번째, 두 번째 요청: `200 OK`
- 세 번째 요청: `Retry-After` 헤더와 JSON body를 포함한 `429 Too Many Requests`

refill window가 지나기 전에 앱을 재시작하고 같은 엔드포인트를 다시 호출해 Redis 기반 rate limit 상태가 유지되는지 확인합니다.

추가 확인:

- Redis가 내려가도 `/api/local/messages`는 계속 동작해야 합니다
- Redis가 내려가면 `/api/redis/messages`는 실패할 수 있습니다
