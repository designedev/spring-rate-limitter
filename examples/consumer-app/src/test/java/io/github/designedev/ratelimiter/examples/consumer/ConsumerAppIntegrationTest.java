package io.github.designedev.ratelimiter.examples.consumer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "ratelimiter.policies.redisPolicy.enabled=false")
@AutoConfigureMockMvc
class ConsumerAppIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void localPolicyIsAppliedPerUserId() throws Exception {
        performLocalRequest("local-user-a").andExpect(status().isOk())
                .andExpect(jsonPath("$.backend").value("local"));
        performLocalRequest("local-user-a").andExpect(status().isOk());
        performLocalRequest("local-user-a").andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").value("rate_limit_exceeded"))
                .andExpect(jsonPath("$.message").value("Rate limit exceeded"))
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
        performLocalRequest("local-user-b").andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions performLocalRequest(String userId) throws Exception {
        return mockMvc.perform(get("/api/local/messages")
                .header("X-User-Id", userId)
                .with(request -> {
                    request.setRemoteAddr("127.0.0.1");
                    return request;
                }));
    }
}
