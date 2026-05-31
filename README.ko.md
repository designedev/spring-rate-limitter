# RateLimiter Spring Boot Starter

`ratelimiter-spring-boot-starter`는 Spring Boot 3.x 애플리케이션에서 사용할 수 있는 Servlet MVC 전용 rate limit starter입니다.

## 지원 범위

- 메서드 레벨 `@RateLimit(name = "...")`
- `public` controller 메서드만 지원
- `IP + userId` 기반 식별자 생성
- Caffeine 기반 local backend
- Lettuce + Bucket4j 기반 Redis backend
- 선택적으로 `Retry-After`를 포함한 기본 `429` 응답 처리 제공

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

제한을 초과하면 starter는 `RateLimitExceededException`을 던집니다. `ratelimiter.response.enabled=true`를 켜면 starter가 `Retry-After` 헤더와 `retryAfterSeconds` JSON body를 포함한 기본 `429` 응답도 함께 제공합니다.

## 설정

최상위 prefix는 `ratelimiter`입니다.

`ratelimiter.policies.<name>`의 `<name>`은 `@RateLimit(name = "<name>")`에 적는 정책 이름과 일치해야 합니다.

### 최상위 및 정책 설정

| Key | 필수 여부 | 기본값 | 의미 |
| --- | --- | --- | --- |
| `enabled` | 아니오 | `true` | starter 전체 활성화 여부입니다. `false`이면 auto-configuration, aspect, validator, 기본 resolver가 생성되지 않습니다. |
| `whitelist[]` | 아니오 | 없음 | 토큰 소비 전에 먼저 검사하는 전역 bypass 목록입니다. `127.0.0.1` 같은 단일 IP와 `10.0.0.0/8`, `2001:db8::/32` 같은 CIDR 대역을 함께 설정할 수 있습니다. 일치하는 요청은 rate limit을 완전히 우회합니다. |
| `response.enabled` | 아니오 | `false` | starter가 기본 `429 Too Many Requests` 응답 처리기를 등록할지 결정합니다. 켜면 차단된 요청에 `Retry-After` 헤더와 `error`, `message`, `retryAfterSeconds` JSON body가 포함됩니다. |
| `policies.<name>.enabled` | 아니오 | `true` | 개별 정책 활성화 여부입니다. `false`로 두면 정책은 등록된 상태로 남지만 토큰을 소비하지 않으므로, 해당 정책이 붙은 호출은 사실상 그대로 통과합니다. |
| `policies.<name>.backend` | 아니오 | `local` | bucket 상태를 어디에 저장할지 결정합니다. `local`은 Caffeine 기반 프로세스 메모리 저장소를 사용하고, `redis`는 Redis에 상태를 저장하며 Lettuce 기반 Redis 지원이 필요합니다. |
| `policies.<name>.tokens-per-consume` | 아니오 | `1` | 요청 1회 처리 시 소비할 토큰 수입니다. 한 번의 호출을 여러 단위로 계산하고 싶을 때 `1`보다 큰 값을 사용합니다. `1` 이상이어야 합니다. |
| `policies.<name>.cache-name` | 아니오 | `ratelimiter` | 내부 bucket key에 붙는 namespace prefix입니다. 실제 저장 key 형태는 `<cache-name>:<policy-name>:<subject-key>`입니다. 여러 애플리케이션이 같은 Redis를 공유할 때 구분용으로 유용합니다. |
| `policies.<name>.local-expiration-after-access` | 아니오 | 정책 bandwidth들 중 가장 오래 걸리는 전체 refill 시간 | local backend 전용 설정입니다. 메모리 내 bucket의 idle timeout을 뜻합니다. 이 시간 동안 해당 subject key에 접근이 없으면 bucket을 제거하고, 다음 요청에서 새로 생성합니다. |
| `policies.<name>.bandwidths[]` | 정책이 활성화된 경우 예 | 없음 | 하나 이상의 Bucket4j bandwidth 규칙입니다. 실제 rate limit은 여기서 정의됩니다. 여러 개를 선언하면 짧은 burst 제한과 긴 기간 제한을 함께 걸 수 있습니다. |

### Bandwidth 설정

| Key | 필수 여부 | 기본값 | 의미 |
| --- | --- | --- | --- |
| `policies.<name>.bandwidths[].capacity` | 예 | 없음 | 해당 bandwidth bucket이 최대 몇 개의 토큰을 담을 수 있는지 의미합니다. `1` 이상이어야 합니다. |
| `policies.<name>.bandwidths[].refill-tokens` | 아니오 | `capacity`와 동일 | 각 `period`마다 몇 개의 토큰을 다시 채울지 의미합니다. 생략하면 해당 bandwidth는 매 주기마다 최대 용량까지 다시 채워집니다. |
| `policies.<name>.bandwidths[].period` | 예 | 없음 | 토큰 refill 주기입니다. Spring `Duration` 형식으로 적으며, 예를 들어 `1s`, `1m`, `1h`처럼 설정합니다. 양수여야 합니다. |
| `policies.<name>.bandwidths[].refill-style` | 아니오 | `greedy` | refill 방식입니다. `greedy`는 시간이 흐르면서 연속적으로 토큰을 보충하고, `intervally`는 주기가 끝날 때마다 묶음으로 토큰을 보충합니다. |

## Resolver SPI

- `ClientIpResolver`
- `RateLimitUserIdResolver`

기본 동작은 다음과 같습니다.

- IP: `HttpServletRequest#getRemoteAddr()`
- User ID: Spring Security가 있으면 `Authentication#getName()`, 없으면 빈 값

whitelist 기능도 최종적으로 `ClientIpResolver`가 반환한 IP 값을 기준으로 동작합니다. resolver를 교체하면 whitelist 판정 기준도 그 값으로 바뀝니다.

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

- `io.github.designedev:ratelimiter-spring-boot-starter:0.1.0-SNAPSHOT`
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
