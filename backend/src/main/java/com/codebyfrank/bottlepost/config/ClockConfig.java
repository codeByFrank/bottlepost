package com.codebyfrank.bottlepost.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${bottlepost.demo-mode:false}") boolean demoMode) {
        return demoMode ? new AdjustableClock(Clock.systemUTC()) : Clock.systemUTC();
    }
}
