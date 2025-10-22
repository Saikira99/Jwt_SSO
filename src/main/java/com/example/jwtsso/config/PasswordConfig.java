package com.example.jwtsso.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Small config that exposes security-related beans used by many services.
 * Placing password encoder here avoids circular dependencies with SecurityConfig.
 */
@Configuration
public class PasswordConfig {

    /**
     * Choose a strength (work factor) that suits your production hardware.
     * 10 is default; 12 is a common secure choice. Measure performance.
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
