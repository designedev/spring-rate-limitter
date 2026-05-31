[README.ko.md로 이동](README.ko.md)

# RateLimiter Spring Boot Starter

`ratelimiter-spring-boot-starter` is a Servlet MVC-only rate limiting starter for Spring Boot 3.x applications.

For Korean users, see [README.ko.md](README.ko.md).

## Scope

- Method-level `@RateLimit(name = "...")`
- Public controller methods only
- Subject key based on `IP + userId`
- Local backend with Caffeine
- Redis backend with Lettuce + Bucket4j
- Optional built-in `429` response handling with `Retry-After`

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

When the limit is exceeded, the starter throws `RateLimitExceededException`. If `ratelimiter.response.enabled=true`, the starter also provides a default `429` response with a `Retry-After` header and a JSON body containing `retryAfterSeconds`.

## Configuration

Top-level prefix: `ratelimiter`

A policy name under `ratelimiter.policies.<name>` must match the name used in `@RateLimit(name = "<name>")`.

### Top-level and policy settings

| Key | Required | Default | Meaning |
| --- | --- | --- | --- |
| `enabled` | no | `true` | Enables or disables the starter as a whole. When `false`, the auto-configuration, aspect, validators, and default resolvers are not created. |
| `whitelist[]` | no | none | Global bypass list checked before token consumption. Entries can be exact IPs such as `127.0.0.1` or CIDR ranges such as `10.0.0.0/8` and `2001:db8::/32`. Matching requests skip rate limiting entirely. |
| `response.enabled` | no | `false` | Enables the built-in `429 Too Many Requests` response handler. When enabled, blocked requests include a `Retry-After` header and a JSON body with `error`, `message`, and `retryAfterSeconds`. |
| `policies.<name>.enabled` | no | `true` | Enables or disables one named policy. A disabled policy stays registered but does not consume tokens, so calls annotated with that policy effectively pass through. |
| `policies.<name>.backend` | no | `local` | Chooses where bucket state is stored. `local` keeps buckets in-process with Caffeine. `redis` keeps bucket state in Redis and requires Lettuce-backed Redis support. |
| `policies.<name>.tokens-per-consume` | no | `1` | Number of tokens removed for each intercepted invocation. Use values greater than `1` when one request should count as multiple units. Must be `>= 1`. |
| `policies.<name>.cache-name` | no | `ratelimiter` | Namespace prefix used for internal bucket keys. The actual storage key shape is `<cache-name>:<policy-name>:<subject-key>`. This is useful when multiple applications share the same Redis instance. |
| `policies.<name>.local-expiration-after-access` | no | the longest full-refill horizon among the policy bandwidths | Local backend only. Idle timeout for an in-memory bucket. If a subject key is not touched for this duration, the local bucket is evicted and recreated on the next request. |
| `policies.<name>.bandwidths[]` | yes when the policy is enabled | none | One or more Bucket4j bandwidth rules applied together. This is where the actual rate limit is defined. Multiple entries let you combine a short burst limit with a longer overall limit. |

### Bandwidth settings

| Key | Required | Default | Meaning |
| --- | --- | --- | --- |
| `policies.<name>.bandwidths[].capacity` | yes | none | Maximum number of tokens the bucket can hold for this bandwidth. Must be `>= 1`. |
| `policies.<name>.bandwidths[].refill-tokens` | no | same value as `capacity` | Number of tokens added back every `period`. Omitting it means this bandwidth refills back to full capacity every period. |
| `policies.<name>.bandwidths[].period` | yes | none | Refill interval written as a Spring `Duration`, for example `1s`, `1m`, or `1h`. Must be a positive duration. |
| `policies.<name>.bandwidths[].refill-style` | no | `greedy` | Refill behavior. `greedy` refills continuously over time. `intervally` refills in chunks when each period completes. |

## Resolver SPI

- `ClientIpResolver`
- `RateLimitUserIdResolver`

Default behavior:

- IP: `HttpServletRequest#getRemoteAddr()`
- User ID: Spring Security `Authentication#getName()` if Spring Security is present, otherwise empty

The whitelist feature uses the final IP returned by `ClientIpResolver`. If you replace the resolver, whitelist matching follows that resolver output.

## Limitations

See [docs/limitations.md](docs/limitations.md).

## Local Publish

Publish the starter to `mavenLocal()`:

```bash
./gradlew publishToMavenLocal
```

This publishes:

- `io.github.designedev:ratelimiter-spring-boot-starter:0.1.0-SNAPSHOT`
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
