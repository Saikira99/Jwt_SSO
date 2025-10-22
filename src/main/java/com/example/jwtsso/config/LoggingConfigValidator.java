package com.example.jwtsso.config;

import com.example.jwtsso.logging.InMemoryLogAppender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class LoggingConfigValidator {

    private static final Logger logger = LoggerFactory.getLogger(LoggingConfigValidator.class);

    @EventListener(ApplicationReadyEvent.class)
    public void validateLoggingConfiguration() {
        InMemoryLogAppender appender = InMemoryLogAppender.getInstance();

        if (appender != null) {
            logger.info("✅ In-Memory Log Appender is ACTIVE and ready");
            logger.info("   - Current log count: {}", appender.getSize());
            logger.info("   - Max capacity: 1000 entries");
        } else {
            logger.warn("⚠️  In-Memory Log Appender is NOT configured!");
            logger.warn("   - In-memory log endpoints will return empty results");
            logger.warn("   - File-based logging will still work");
        }
    }
}