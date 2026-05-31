package io.github.designedev.ratelimiter.aop;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.designedev.ratelimiter.annotation.RateLimit;
import io.github.designedev.ratelimiter.exception.RateLimitKeyResolutionException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = RateLimitAspectIntegrationTest.TestApplication.class,
        properties = {
                "ratelimiter.response.enabled=true",
                "ratelimiter.whitelist[0]=10.0.0.0/8",
                "ratelimiter.policies.demo.tokens-per-consume=1",
                "ratelimiter.policies.demo.bandwidths[0].capacity=2",
                "ratelimiter.policies.demo.bandwidths[0].refill-tokens=2",
                "ratelimiter.policies.demo.bandwidths[0].period=1h",
                "ratelimiter.policies.demo.bandwidths[0].refill-style=greedy"
        }
)
@AutoConfigureMockMvc
class RateLimitAspectIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void controllerPublicMethodIsLimitedByCompositeIdentity() throws Exception {
        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("172.16.0.1");
                            return request;
                        })
                        .with(user("alice")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("172.16.0.1");
                            return request;
                        })
                        .with(user("alice")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("172.16.0.1");
                            return request;
                        })
                        .with(user("alice")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").value("rate_limit_exceeded"))
                .andExpect(jsonPath("$.message").value("Rate limit exceeded"))
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());

        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("172.16.0.1");
                            return request;
                        })
                        .with(user("bob")))
                .andExpect(status().isOk());
    }

    @Test
    void whitelistedIpBypassesControllerRateLimit() throws Exception {
        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("10.0.0.25");
                            return request;
                        })
                        .with(user("alice")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("10.0.0.25");
                            return request;
                        })
                        .with(user("alice")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/limited")
                        .with(request -> {
                            request.setRemoteAddr("10.0.0.25");
                            return request;
                        })
                        .with(user("alice")))
                .andExpect(status().isOk());
    }

    @Test
    void serviceMethodAnnotationIsIgnored() throws Exception {
        mockMvc.perform(get("/service")).andExpect(status().isOk());
        mockMvc.perform(get("/service")).andExpect(status().isOk());
        mockMvc.perform(get("/service")).andExpect(status().isOk());
    }

    @SpringBootConfiguration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {

        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
            http.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
            http.csrf(csrf -> csrf.disable());
            return http.build();
        }

        @Bean
        TestService testService() {
            return new TestService();
        }

        @Bean
        TestController testController(TestService testService) {
            return new TestController(testService);
        }

        @Bean
        TestExceptionHandler testExceptionHandler() {
            return new TestExceptionHandler();
        }
    }

    @RestController
    static class TestController {

        private final TestService testService;

        TestController(TestService testService) {
            this.testService = testService;
        }

        @GetMapping("/limited")
        @RateLimit(name = "demo")
        public String limited() {
            return "ok";
        }

        @GetMapping("/service")
        public String service() {
            return testService.serviceLimited();
        }
    }

    @Service
    static class TestService {

        @RateLimit(name = "demo")
        public String serviceLimited() {
            return "service";
        }
    }

    @RestControllerAdvice
    static class TestExceptionHandler {

        @ExceptionHandler(RateLimitKeyResolutionException.class)
        ResponseEntity<Void> handleKeyResolutionFailure() {
            return ResponseEntity.badRequest().build();
        }
    }
}
