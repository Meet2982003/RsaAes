package com.mt.webcrypto.service;

import java.time.Duration;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.command.CommandAsyncExecutor;
import org.springframework.stereotype.Service;

import com.mt.webcrypto.config.RateLimiterProperties;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.redisson.cas.RedissonBasedProxyManager;

@Service
public class RateLimiterService {

    private final ProxyManager<String> proxyManager;
    private final RateLimiterProperties properties;

    public RateLimiterService(RedissonClient redissonClient, RateLimiterProperties properties) {
        CommandAsyncExecutor executor = ((Redisson) redissonClient).getCommandExecutor();
        // Initialize the ProxyManager to use Redisson for distributed rate-limiting
        this.proxyManager = RedissonBasedProxyManager.builderFor(executor).build();
        this.properties = properties;
    }

    /**
     * Creates a bucket configuration based on the rate-limiter properties.
     * Configures the bucket to allow 5 requests per 10 seconds.
     */
    private BucketConfiguration createBucketConfig() {
        int requestsPerSecond = properties.getRequestsPerSecond(); // 5 requests per second
        int refillInterval = properties.getRefillIntervalSeconds(); // Refill interval in seconds (10 seconds)
        int capacity = properties.getCapacity(); // Max capacity (5)

        // Create a refill strategy: greedy means we consume as many as possible,
        // refilled every interval.
        Refill refill = Refill.greedy(requestsPerSecond, Duration.ofSeconds(refillInterval));

        // Set the bandwidth limit: the max number of requests in a given period
        // (capacity)
        Bandwidth limit = Bandwidth.classic(capacity, refill);

        // Return the bucket configuration with the above rate-limiting strategy
        return BucketConfiguration.builder()
                .addLimit(limit)
                .build();
    }

    /**
     * Resolves the rate-limiting bucket for a given client.
     * Each client (identified by their clientId) will have a separate rate-limiting
     * bucket.
     *
     * @param clientId The client ID (e.g., user IP, API key, etc.)
     * @return The resolved rate-limiting bucket
     */
    public Bucket resolveBucket(String clientId) {
        // The bucket is created and managed with a proxy based on the clientId.
        return proxyManager.builder().build(clientId, this::createBucketConfig);
    }
}
