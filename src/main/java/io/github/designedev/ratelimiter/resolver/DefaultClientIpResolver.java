package io.github.designedev.ratelimiter.resolver;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

public class DefaultClientIpResolver implements ClientIpResolver {

    @Override
    public String resolve(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        return StringUtils.hasText(remoteAddr) ? remoteAddr.trim() : null;
    }
}

