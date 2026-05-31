package io.github.designedev.ratelimiter.examples.consumer;

import io.github.designedev.ratelimiter.annotation.RateLimit;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MessageController {

    @GetMapping("/local/messages")
    @RateLimit(name = "localPolicy")
    public Map<String, String> localMessages() {
        return Map.of(
                "backend", "local",
                "message", "ok"
        );
    }

    @GetMapping("/redis/messages")
    @RateLimit(name = "redisPolicy")
    public Map<String, String> redisMessages() {
        return Map.of(
                "backend", "redis",
                "message", "ok"
        );
    }
}

