package io.github.designedev.ratelimiter.resolver;

import jakarta.servlet.http.HttpServletRequest;

@FunctionalInterface
public interface ClientIpResolver {

    String resolve(HttpServletRequest request);
}

