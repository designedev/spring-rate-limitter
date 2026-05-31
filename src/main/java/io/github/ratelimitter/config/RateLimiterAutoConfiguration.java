package io.github.ratelimitter.config;

import io.github.bucket4j.Bucket;
import io.github.ratelimitter.aop.RateLimitAspect;
import io.github.ratelimitter.internal.RateLimitManager;
import io.github.ratelimitter.internal.RedisProxyManagerFactory;
import io.github.ratelimitter.resolver.ClientIpResolver;
import io.github.ratelimitter.resolver.DefaultClientIpResolver;
import io.github.ratelimitter.resolver.NoOpRateLimitUserIdResolver;
import io.github.ratelimitter.resolver.RateLimitUserIdResolver;
import io.github.ratelimitter.resolver.SpringSecurityRateLimitUserIdResolver;
import io.github.ratelimitter.validation.RateLimitAnnotationValidator;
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
