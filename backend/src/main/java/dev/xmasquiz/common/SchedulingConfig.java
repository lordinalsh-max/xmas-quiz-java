package dev.xmasquiz.common;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} methods (the question deadline check). They run on virtual threads. */
@Configuration
@EnableScheduling
class SchedulingConfig {
}
