package io.github.designedev.ratelimiter.response;

import io.github.designedev.ratelimiter.exception.RateLimitExceededException;
import org.springframework.http.ResponseEntity;

@FunctionalInterface
public interface RateLimitResponseCustomizer {

    ResponseEntity<?> buildResponse(RateLimitExceededException exception);
}
