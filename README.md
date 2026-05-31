[README.ko.md로 이동](README.ko.md)

# Rate Limitter Spring Boot Starter

`rate-limitter-spring-boot-starter` is a Servlet MVC-only rate limiting starter for Spring Boot 3.x applications.

For Korean users, see [README.ko.md](README.ko.md).

## Scope

- Method-level `@RateLimit(name = "...")`
- Public controller methods only
- Subject key based on `IP + userId`
- Local backend with Caffeine
- Redis backend with Lettuce + Bucket4j
- No built-in `@ControllerAdvice`

## Quick Start

Add the starter and, if you use Redis-backed policies, also add `spring-boot-starter-data-redis`.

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

When the limit is exceeded, the starter throws `RateLimitExceededException`. The application decides how that exception should map to an HTTP response.

## Configuration

Top-level prefix: `ratelimiter`

- `enabled`: enables or disables the starter
- `policies.<name>.enabled`: enables or disables one policy
- `policies.<name>.backend`: `local` or `redis`
- `policies.<name>.tokens-per-consume`: tokens consumed per invocation
- `policies.<name>.cache-name`: namespace prefix for stored bucket keys
- `policies.<name>.local-expiration-after-access`: optional local backend idle expiration override
- `policies.<name>.bandwidths[]`: one or more Bucket4j bandwidth definitions
- `policies.<name>.bandwidths[].capacity`
- `policies.<name>.bandwidths[].refill-tokens`
- `policies.<name>.bandwidths[].period`
- `policies.<name>.bandwidths[].refill-style`: `greedy` or `intervally`

## Resolver SPI

- `ClientIpResolver`
- `RateLimitUserIdResolver`

Default behavior:

- IP: `HttpServletRequest#getRemoteAddr()`
- User ID: Spring Security `Authentication#getName()` if Spring Security is present, otherwise empty

## Limitations

See [docs/limitations.md](docs/limitations.md).

## Local Publish

Publish the starter to `mavenLocal()`:

```bash
./gradlew publishToMavenLocal
```

This publishes:

- `io.github.ratelimitter:rate-limitter-spring-boot-starter:0.1.0-SNAPSHOT`
- main jar
- sources jar
- javadoc jar
- pom

## Consumer Example

A standalone consumer app is available at [examples/consumer-app](examples/consumer-app).

Typical verification flow:

```bash
./gradlew publishToMavenLocal
./gradlew -p examples/consumer-app test
./gradlew -p examples/consumer-app bootRun
```

You can also run the example directly from its own directory with `./gradlew test` after publishing the starter locally.

For Redis smoke testing, start `redis-server` on `localhost:6379` first and follow [examples/consumer-app/README.md](examples/consumer-app/README.md).
