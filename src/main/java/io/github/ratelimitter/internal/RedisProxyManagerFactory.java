package io.github.ratelimitter.internal;

import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.github.ratelimitter.exception.RateLimitConfigurationException;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.RedisClient;
import io.lettuce.core.cluster.RedisClusterClient;
import java.time.Duration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

public class RedisProxyManagerFactory {

    private final ProxyManager<byte[]> proxyManager;

    public RedisProxyManagerFactory(LettuceConnectionFactory connectionFactory) {
        this.proxyManager = buildProxyManager(connectionFactory);
    }

    public ProxyManager<byte[]> getProxyManager() {
        return proxyManager;
    }

    private static ProxyManager<byte[]> buildProxyManager(LettuceConnectionFactory connectionFactory) {
        AbstractRedisClient nativeClient = connectionFactory.getNativeClient();
        if (nativeClient instanceof RedisClient redisClient) {
            return Bucket4jLettuce.casBasedBuilder(redisClient)
                    .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(Duration.ofSeconds(5)))
                    .build();
        }
        if (nativeClient instanceof RedisClusterClient clusterClient) {
            return Bucket4jLettuce.casBasedBuilder(clusterClient)
                    .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(Duration.ofSeconds(5)))
                    .build();
        }

        throw new RateLimitConfigurationException(
                "Unsupported Lettuce native client type: " + (nativeClient == null ? "null" : nativeClient.getClass().getName())
        );
    }
}
