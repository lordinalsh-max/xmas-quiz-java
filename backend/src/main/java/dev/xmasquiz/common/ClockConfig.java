package dev.xmasquiz.common;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One injectable {@link Clock} instead of {@code now()} calls scattered around the code.
 * Tests can swap in {@code Clock.fixed(...)}, and Phase 2's answer deadlines need it.
 */
@Configuration
class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
