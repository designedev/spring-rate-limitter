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
