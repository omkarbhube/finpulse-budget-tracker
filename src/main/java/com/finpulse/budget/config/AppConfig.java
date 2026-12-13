package com.finpulse.budget.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Application-wide beans. A {@link Clock} bean is injected everywhere the current
 * date is required, which keeps the analytics logic deterministic and unit-testable.
 */
@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
