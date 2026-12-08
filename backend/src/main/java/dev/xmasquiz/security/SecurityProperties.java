package dev.xmasquiz.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe configuration bound from {@code xmasquiz.security.*}. Records work as immutable
 * {@code @ConfigurationProperties} with constructor binding. {@code @Validated} makes the app
 * fail at startup if the admin key is missing or too short.
 *
 * @param adminKey shared secret for quiz authoring, sent as {@code Authorization: Bearer <key>}
 */
@Validated
@ConfigurationProperties("xmasquiz.security")
public record SecurityProperties(@NotBlank @Size(min = 12) String adminKey) {
}
