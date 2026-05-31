package io.github.designedev.ratelimiter.examples.consumer;

import io.github.designedev.ratelimiter.resolver.RateLimitUserIdResolver;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.util.StringUtils;

@SpringBootApplication
public class ConsumerAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsumerAppApplication.class, args);
    }

    @Bean
    RateLimitUserIdResolver headerRateLimitUserIdResolver() {
        return request -> {
            String userId = request.getHeader("X-User-Id");
            return StringUtils.hasText(userId) ? userId.trim() : null;
        };
    }
}
