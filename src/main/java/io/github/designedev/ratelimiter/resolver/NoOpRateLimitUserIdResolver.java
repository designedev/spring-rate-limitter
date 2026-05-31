package io.github.designedev.ratelimiter.resolver;

import jakarta.servlet.http.HttpServletRequest;

public class NoOpRateLimitUserIdResolver implements RateLimitUserIdResolver {

    @Override
    public String resolve(HttpServletRequest request) {
        return null;
    }
}

