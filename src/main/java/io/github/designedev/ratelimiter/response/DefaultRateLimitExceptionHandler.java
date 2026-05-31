package io.github.designedev.ratelimiter.response;

import io.github.designedev.ratelimiter.exception.RateLimitExceededException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class DefaultRateLimitExceptionHandler {

    private final RateLimitResponseCustomizer responseCustomizer;

    public DefaultRateLimitExceptionHandler(RateLimitResponseCustomizer responseCustomizer) {
        this.responseCustomizer = responseCustomizer;
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<?> handleRateLimitExceeded(RateLimitExceededException exception) {
        return responseCustomizer.buildResponse(exception);
    }
}
