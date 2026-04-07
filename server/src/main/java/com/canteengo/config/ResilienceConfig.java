package com.canteengo.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class ResilienceConfig {

    public boolean isRazorpayCircuitOpen() {
        log.debug("Razorpay circuit breaker status check — see /actuator/health");
        return false;
    }

    public boolean isEmailCircuitOpen() {
        log.debug("Email circuit breaker status check — see /actuator/health");
        return false;
    }
}
