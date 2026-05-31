package io.github.designedev.ratelimiter.response;

import io.github.designedev.ratelimiter.exception.RateLimitExceededException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class DefaultRateLimitResponseCustomizer implements RateLimitResponseCustomizer {

    @Override
    public ResponseEntity<?> buildResponse(RateLimitExceededException exception) {
        long retryAfterSeconds = exception.getRetryAfterSeconds();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "rate_limit_exceeded");
        body.put("message", "Rate limit exceeded");
        body.put("retryAfterSeconds", retryAfterSeconds);

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds))
                .body(body);
    }
}
