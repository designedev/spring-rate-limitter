# Rate Limitter Spring Boot Starter

`rate-limitter-spring-boot-starter`는 Spring Boot 3.x 애플리케이션에서 사용할 수 있는 Servlet MVC 전용 rate limit starter입니다.

## 지원 범위

- 메서드 레벨 `@RateLimit(name = "...")`
- `public` controller 메서드만 지원
- `IP + userId` 기반 식별자 생성
- Caffeine 기반 local backend
- Lettuce + Bucket4j 기반 Redis backend
- 기본 `@ControllerAdvice` 미포함

## 빠른 시작

starter를 추가하고, Redis 정책을 사용할 경우 `spring-boot-starter-data-redis`도 함께 추가합니다.

```java
@RestController
class DemoController {

    @GetMapping("/api/messages")
    @RateLimit(name = "messages")
    String messages() {
        return "ok";
    }
}
```

```yaml
ratelimiter:
  policies:
    messages:
      backend: local
      tokens-per-consume: 1
      bandwidths:
        - capacity: 10
          refill-tokens: 10
          period: 1s
          refill-style: greedy
        - capacity: 1000
          refill-tokens: 1000
          period: 1h
          refill-style: greedy
```

제한을 초과하면 starter는 `RateLimitExceededException`을 던집니다. HTTP 응답 형태는 애플리케이션이 직접 결정해야 합니다.

## 설정

최상위 prefix는 `ratelimiter`입니다.

- `enabled`: starter 전체 활성화 여부
- `policies.<name>.enabled`: 개별 정책 활성화 여부
- `policies.<name>.backend`: `local` 또는 `redis`
- `policies.<name>.tokens-per-consume`: 호출 1회당 소비할 토큰 수
- `policies.<name>.cache-name`: bucket 저장 key namespace
- `policies.<name>.local-expiration-after-access`: local backend idle expiration override
- `policies.<name>.bandwidths[]`: 하나 이상의 Bucket4j bandwidth 정의
- `policies.<name>.bandwidths[].capacity`
- `policies.<name>.bandwidths[].refill-tokens`
- `policies.<name>.bandwidths[].period`
- `policies.<name>.bandwidths[].refill-style`: `greedy` 또는 `intervally`

## Resolver SPI

- `ClientIpResolver`
- `RateLimitUserIdResolver`

기본 동작은 다음과 같습니다.

- IP: `HttpServletRequest#getRemoteAddr()`
- User ID: Spring Security가 있으면 `Authentication#getName()`, 없으면 빈 값

## 주의사항

- `public controller method`에만 적용됩니다.
- `service`, `repository`, 일반 bean 메서드는 지원 대상이 아닙니다.
- Spring AOP는 프록시 기반이므로 `self-invocation`은 가로채지 못합니다.
- `final class`, `final method`, non-public method는 프록시 적용이 제한될 수 있습니다.
- V1은 `X-Forwarded-For` 신뢰 정책을 구현하지 않습니다.
- `local` backend는 프로세스 로컬 상태이므로 다중 인스턴스 환경에서 전역 제한을 보장하지 않습니다.
- Redis backend는 Lettuce와 `LettuceConnectionFactory`가 있을 때만 활성화됩니다.

추가 제약은 [docs/limitations.md](docs/limitations.md)를 참고하십시오.

## 로컬 배포

starter를 `mavenLocal()`에 배포하려면 다음 명령을 실행합니다.

```bash
./gradlew publishToMavenLocal
```

배포 결과로 다음 아티팩트가 로컬 Maven 저장소에 올라갑니다.

- `io.github.ratelimitter:rate-limitter-spring-boot-starter:0.1.0-SNAPSHOT`
- main jar
- sources jar
- javadoc jar
- pom

## 소비 예제 프로젝트

신규 프로젝트 소비 검증용 예제 앱은 [examples/consumer-app](examples/consumer-app)에 있습니다.

권장 검증 순서는 다음과 같습니다.

```bash
./gradlew publishToMavenLocal
./gradlew -p examples/consumer-app test
./gradlew -p examples/consumer-app bootRun
```

starter를 먼저 로컬에 배포한 뒤에는 예제 앱 디렉터리로 이동해서 `./gradlew test`로도 실행할 수 있습니다.

Redis 스모크 테스트는 `redis-server`가 `localhost:6379`에서 실행 중이어야 하며, 자세한 절차는 [examples/consumer-app/README.ko.md](examples/consumer-app/README.ko.md)를 참고하십시오.
