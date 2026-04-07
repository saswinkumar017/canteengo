package com.canteengo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "canteengo.rate-limit.redis")
public class RateLimitRedisProperties {

    private String url = "redis://localhost:6379";
}
