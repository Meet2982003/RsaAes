package com.mt.webcrypto.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimiterProperties {

    private int requestsPerSecond;
    private int refillIntervalSeconds;
    private int capacity;

    public int getRequestsPerSecond() {
        return requestsPerSecond;
    }

    public void setRequestsPerSecond(int requestsPerSecond) {
        this.requestsPerSecond = requestsPerSecond;
    }

    public int getRefillIntervalSeconds() {
        return refillIntervalSeconds;
    }

    public void setRefillIntervalSeconds(int refillIntervalSeconds) {
        this.refillIntervalSeconds = refillIntervalSeconds;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
}
