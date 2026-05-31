package io.github.ratelimitter.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ratelimitter.internal.RedisProxyManagerFactory;
import io.github.ratelimitter.resolver.ClientIpResolver;
import io.github.ratelimitter.resolver.RateLimitUserIdResolver;
import io.github.ratelimitter.validation.RateLimitAnnotationValidator;
import io.lettuce.core.RedisClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

class RateLimiterAutoConfigurationTest {

    @AfterEach
    void resetSystemProperties() {
        System.clearProperty("spring.data.redis.host");
        System.clearProperty("spring.data.redis.port");
    }

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RateLimiterAutoConfiguration.class))
            .withPropertyValues(
                    "ratelimiter.policies.demo.tokens-per-consume=1",
                    "ratelimiter.policies.demo.bandwidths[0].capacity=5",
                    "ratelimiter.policies.demo.bandwidths[0].refill-tokens=5",
                    "ratelimiter.policies.demo.bandwidths[0].period=1m",
                    "ratelimiter.policies.demo.bandwidths[0].refill-style=greedy"
            );

    @Test
    void createsDefaultBeansForLocalPolicy() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(ClientIpResolver.class);
            assertThat(context).hasSingleBean(RateLimitUserIdResolver.class);
            assertThat(context).hasSingleBean(RateLimitAnnotationValidator.class);
        });
    }

    @Test
    void backsOffWhenCustomResolverBeansExist() {
        contextRunner.withUserConfiguration(CustomResolverConfiguration.class)
                .run(context -> {
                    assertThat(context.getBean(ClientIpResolver.class)).isSameAs(CustomResolverConfiguration.CLIENT_IP_RESOLVER);
                    assertThat(context.getBean(RateLimitUserIdResolver.class)).isSameAs(CustomResolverConfiguration.USER_ID_RESOLVER);
                });
    }

    @Test
    void supportsDisabledPolicyWithoutBandwidths() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RateLimiterAutoConfiguration.class))
                .withPropertyValues("ratelimiter.policies.demo.enabled=false")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void createsRedisSupportWhenLettuceFactoryIsPresent() {
        contextRunner.withPropertyValues("ratelimiter.policies.demo.backend=redis")
                .withUserConfiguration(RedisConfiguration.class)
                .run(context -> {
                    assertThat(context).hasSingleBean(RedisProxyManagerFactory.class);
                    assertThat(context).hasNotFailed();
                });
    }

    @Test
    void createsRedisSupportWhenBootConfiguresLettuceFactory() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RedisAutoConfiguration.class, RateLimiterAutoConfiguration.class))
                .withPropertyValues(
                        "spring.data.redis.host=localhost",
                        "spring.data.redis.port=6379",
                        "ratelimiter.policies.demo.backend=redis",
                        "ratelimiter.policies.demo.tokens-per-consume=1",
                        "ratelimiter.policies.demo.bandwidths[0].capacity=5",
                        "ratelimiter.policies.demo.bandwidths[0].refill-tokens=5",
                        "ratelimiter.policies.demo.bandwidths[0].period=1m",
                        "ratelimiter.policies.demo.bandwidths[0].refill-style=greedy"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(LettuceConnectionFactory.class);
                    assertThat(context).hasSingleBean(RedisProxyManagerFactory.class);
                    assertThat(context).hasNotFailed();
                });
    }

    @Test
    void topLevelDisableTurnsAutoConfigurationOff() {
        contextRunner.withPropertyValues("ratelimiter.enabled=false")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(ClientIpResolver.class);
                    assertThat(context).doesNotHaveBean(RateLimitAnnotationValidator.class);
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomResolverConfiguration {

        private static final ClientIpResolver CLIENT_IP_RESOLVER = request -> "custom-ip";
        private static final RateLimitUserIdResolver USER_ID_RESOLVER = request -> "custom-user";

        @Bean
        ClientIpResolver clientIpResolver() {
            return CLIENT_IP_RESOLVER;
        }

        @Bean
        RateLimitUserIdResolver rateLimitUserIdResolver() {
            return USER_ID_RESOLVER;
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class RedisConfiguration {

        @Bean
        RedisClient redisClient() {
            return RedisClient.create("redis://localhost:6379");
        }

        @Bean
        LettuceConnectionFactory lettuceConnectionFactory(RedisClient redisClient) {
            LettuceConnectionFactory connectionFactory = mock(LettuceConnectionFactory.class);
            when(connectionFactory.getNativeClient()).thenReturn(redisClient);
            return connectionFactory;
        }
    }
}
