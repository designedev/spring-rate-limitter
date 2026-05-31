package io.github.designedev.ratelimiter.validation;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.designedev.ratelimiter.annotation.RateLimit;
import io.github.designedev.ratelimiter.exception.RateLimitConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;

@ExtendWith(OutputCaptureExtension.class)
class RateLimitAnnotationValidatorTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(io.github.designedev.ratelimiter.config.RateLimiterAutoConfiguration.class))
            .withPropertyValues(
                    "ratelimiter.policies.demo.tokens-per-consume=1",
                    "ratelimiter.policies.demo.bandwidths[0].capacity=5",
                    "ratelimiter.policies.demo.bandwidths[0].refill-tokens=5",
                    "ratelimiter.policies.demo.bandwidths[0].period=1m",
                    "ratelimiter.policies.demo.bandwidths[0].refill-style=greedy"
            );

    @Test
    void logsWarningsForUnsupportedTargets(CapturedOutput output) {
        contextRunner.withUserConfiguration(UnsupportedTargetConfiguration.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(output.getAll()).contains("@RateLimit on non-controller method will not be applied");
                    assertThat(output.getAll()).contains("@RateLimit on non-public method will not be applied");
                    assertThat(output.getAll()).contains("@RateLimit declared on final method may not be proxied correctly");
                });
    }

    @Test
    void failsFastWhenPolicyIsMissing() {
        contextRunner.withUserConfiguration(MissingPolicyConfiguration.class)
                .run(context -> {
                    assertThat(context.getStartupFailure()).isInstanceOf(RateLimitConfigurationException.class);
                    assertThat(context.getStartupFailure().getMessage()).contains("unknown rate limit policy");
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class UnsupportedTargetConfiguration {

        @Bean
        UnsupportedRateLimitedService unsupportedRateLimitedService() {
            return new UnsupportedRateLimitedService();
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class MissingPolicyConfiguration {

        @Bean
        MissingPolicyService missingPolicyService() {
            return new MissingPolicyService();
        }
    }

    @Service
    static class UnsupportedRateLimitedService {

        @RateLimit(name = "demo")
        final String finalMethod() {
            return "ok";
        }

        @RateLimit(name = "demo")
        String packagePrivateMethod() {
            return "ok";
        }
    }

    @Service
    static class MissingPolicyService {

        @RateLimit(name = "missing")
        public String missingPolicy() {
            return "ok";
        }
    }
}
