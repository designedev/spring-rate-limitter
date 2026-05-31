package io.github.designedev.ratelimiter.internal;

import io.github.designedev.ratelimiter.exception.RateLimitKeyResolutionException;
import io.github.designedev.ratelimiter.resolver.ClientIpResolver;
import io.github.designedev.ratelimiter.resolver.RateLimitUserIdResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.util.StringUtils;

final class RateLimitSubjectKeyResolver {

    private final ClientIpResolver clientIpResolver;
    private final RateLimitUserIdResolver userIdResolver;

    RateLimitSubjectKeyResolver(ClientIpResolver clientIpResolver, RateLimitUserIdResolver userIdResolver) {
        this.clientIpResolver = clientIpResolver;
        this.userIdResolver = userIdResolver;
    }

    String resolve(HttpServletRequest request) {
        return resolve(clientIpResolver.resolve(request), request);
    }

    String resolve(String resolvedClientIp, HttpServletRequest request) {
        String ip = normalize(resolvedClientIp);
        String userId = normalize(userIdResolver.resolve(request));

        if (!StringUtils.hasText(ip) && !StringUtils.hasText(userId)) {
            throw new RateLimitKeyResolutionException(
                    "Unable to resolve a rate limit subject key because both client IP and user ID are empty"
            );
        }

        if (StringUtils.hasText(ip) && StringUtils.hasText(userId)) {
            return "ip:" + encode(ip) + "|user:" + encode(userId);
        }
        if (StringUtils.hasText(ip)) {
            return "ip:" + encode(ip);
        }
        return "user:" + encode(userId);
    }

    private static String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
