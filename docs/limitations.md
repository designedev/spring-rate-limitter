# Limitations

## Supported Targets

- Only public controller methods are supported.
- Only method-level `@RateLimit` is supported.
- Service, repository, and arbitrary bean methods are not supported targets.

## AOP Limitations

- Spring AOP is proxy-based.
- Self-invocation is not intercepted.
- Final classes and final methods can prevent correct proxy behavior.
- Non-public methods are not intercepted.

## Request Identity

- V1 does not implement `X-Forwarded-For` trust handling.
- Override `ClientIpResolver` if proxy-aware IP extraction is required.
- Whitelist matching uses the final value returned by `ClientIpResolver`.
- Whitelist entries are intended for literal IPs and CIDR ranges.

## Local Backend

- Local backend state is process-local.
- In multi-instance deployments, `local` does not provide cluster-wide throttling.
- Local backend storage uses Caffeine and evicts idle buckets after the computed refill horizon unless overridden.

## Redis Backend

- Redis backend requires Lettuce.
- Redis behavior is enabled only when Spring Data Redis and a `LettuceConnectionFactory` are present.
