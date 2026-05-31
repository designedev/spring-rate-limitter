package io.github.designedev.ratelimiter.config;

import io.github.bucket4j.Bucket;
import io.github.designedev.ratelimiter.aop.RateLimitAspect;
import io.github.designedev.ratelimiter.internal.RateLimitManager;
import io.github.designedev.ratelimiter.internal.RedisProxyManagerFactory;
import io.github.designedev.ratelimiter.response.DefaultRateLimitExceptionHandler;
import io.github.designedev.ratelimiter.response.DefaultRateLimitResponseCustomizer;
import io.github.designedev.ratelimiter.resolver.ClientIpResolver;
import io.github.designedev.ratelimiter.resolver.DefaultClientIpResolver;
import io.github.designedev.ratelimiter.resolver.NoOpRateLimitUserIdResolver;
import io.github.designedev.ratelimiter.resolver.RateLimitUserIdResolver;
import io.github.designedev.ratelimiter.response.RateLimitResponseCustomizer;
import io.github.designedev.ratelimiter.resolver.SpringSecurityRateLimitUserIdResolver;
import io.github.designedev.ratelimiter.validation.RateLimitAnnotationValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

@AutoConfiguration(after = RedisAutoConfiguration.class)
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnClass({HttpServletRequest.class, Bucket.class})
@ConditionalOnProperty(prefix = "ratelimiter", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(RateLimiterProperties.class)
public class RateLimiterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    ClientIpResolver clientIpResolver() {
        return new DefaultClientIpResolver();
    }

    @Bean
    @ConditionalOnMissingBean(RateLimitUserIdResolver.class)
    @ConditionalOnMissingClass("org.springframework.security.core.context.SecurityContextHolder")
    RateLimitUserIdResolver noOpRateLimitUserIdResolver() {
        return new NoOpRateLimitUserIdResolver();
    }

    @Bean
    @ConditionalOnMissingBean
    RateLimitManager rateLimitManager(
            RateLimiterProperties properties,
            ClientIpResolver clientIpResolver,
            RateLimitUserIdResolver userIdResolver,
            ObjectProvider<RedisProxyManagerFactory> redisProxyManagerFactory
    ) {
        return RateLimitManager.create(
                properties,
                clientIpResolver,
                userIdResolver,
                redisProxyManagerFactory.getIfAvailable()
        );
    }

    @Bean
    @ConditionalOnMissingBean
    RateLimitAspect rateLimitAspect(RateLimitManager rateLimitManager) {
        return new RateLimitAspect(rateLimitManager);
    }

    @Bean
    @ConditionalOnMissingBean
    RateLimitAnnotationValidator rateLimitAnnotationValidator(
            ListableBeanFactory beanFactory,
            RateLimiterProperties properties
    ) {
        return new RateLimitAnnotationValidator(beanFactory, properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "ratelimiter.response", name = "enabled", havingValue = "true")
    @ConditionalOnMissingBean(RateLimitResponseCustomizer.class)
    RateLimitResponseCustomizer rateLimitResponseCustomizer() {
        return new DefaultRateLimitResponseCustomizer();
    }

    @Bean
    @ConditionalOnProperty(prefix = "ratelimiter.response", name = "enabled", havingValue = "true")
    @ConditionalOnMissingBean(DefaultRateLimitExceptionHandler.class)
    DefaultRateLimitExceptionHandler defaultRateLimitExceptionHandler(
            RateLimitResponseCustomizer responseCustomizer
    ) {
        return new DefaultRateLimitExceptionHandler(responseCustomizer);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.security.core.context.SecurityContextHolder")
    static class SpringSecurityResolverConfiguration {

        @Bean
        @ConditionalOnMissingBean(RateLimitUserIdResolver.class)
        RateLimitUserIdResolver springSecurityRateLimitUserIdResolver() {
            return new SpringSecurityRateLimitUserIdResolver();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = {
            "org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory",
            "io.github.bucket4j.redis.lettuce.Bucket4jLettuce",
            "io.lettuce.core.AbstractRedisClient"
    })
    @ConditionalOnBean(LettuceConnectionFactory.class)
    static class RedisRateLimiterConfiguration {

        @Bean
        @ConditionalOnMissingBean
        RedisProxyManagerFactory redisProxyManagerFactory(LettuceConnectionFactory connectionFactory) {
            return new RedisProxyManagerFactory(connectionFactory);
        }
    }
}
