package com.canteengo.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "canteengo.rate-limit.distributed", havingValue = "true")
public class DistributedRateLimitConfig {

    @Bean
    public RedisClient redisClient(RateLimitRedisProperties properties) {
        RedisClient client = RedisClient.create(properties.getUrl());
        log.info("Redis rate limiter client created: {}", properties.getUrl());
        return client;
    }

    @Bean
    public ProxyManager<String> proxyManager(RedisClient redisClient) {
        RedisCodec<String, byte[]> codec = RedisCodec.of(
                StringCodec.UTF8,
                ByteArrayCodec.INSTANCE
        );
        var connection = redisClient.connect(codec);
        return LettuceBasedProxyManager.builderFor(connection).build();
    }

    @Bean
    public Bucket authRateLimitBucket(ProxyManager<String> proxyManager) {
        BucketConfiguration config = BucketConfiguration.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(5)
                        .refillGreedy(5, Duration.ofMinutes(1))
                        .build())
                .build();
        return proxyManager.builder().build("auth_limit", config);
    }
}
