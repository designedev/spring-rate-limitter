package io.github.designedev.ratelimiter.internal;

import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.github.designedev.ratelimiter.exception.RateLimitConfigurationException;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.RedisClient;
import io.lettuce.core.cluster.RedisClusterClient;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

public class RedisProxyManagerFactory {

    private final LettuceConnectionFactory connectionFactory;
    private final Map<Duration, ProxyManager<byte[]>> proxyManagers = new ConcurrentHashMap<>();

    public RedisProxyManagerFactory(LettuceConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public ProxyManager<byte[]> getProxyManager(Duration bucketStateExpiration) {
        return proxyManagers.computeIfAbsent(bucketStateExpiration, duration -> buildProxyManager(connectionFactory, duration));
    }

    private static ProxyManager<byte[]> buildProxyManager(
            LettuceConnectionFactory connectionFactory,
            Duration bucketStateExpiration
    ) {
        AbstractRedisClient nativeClient = connectionFactory.getNativeClient();
        if (nativeClient instanceof RedisClient redisClient) {
            return Bucket4jLettuce.casBasedBuilder(redisClient)
                    .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(bucketStateExpiration))
                    .build();
        }
        if (nativeClient instanceof RedisClusterClient clusterClient) {
            return Bucket4jLettuce.casBasedBuilder(clusterClient)
                    .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(bucketStateExpiration))
                    .build();
        }

        throw new RateLimitConfigurationException(
                "Unsupported Lettuce native client type: " + (nativeClient == null ? "null" : nativeClient.getClass().getName())
        );
    }
}
