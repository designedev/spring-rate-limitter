package io.github.designedev.ratelimiter.resolver;

import jakarta.servlet.http.HttpServletRequest;

@FunctionalInterface
public interface RateLimitUserIdResolver {

    String resolve(HttpServletRequest request);
}

