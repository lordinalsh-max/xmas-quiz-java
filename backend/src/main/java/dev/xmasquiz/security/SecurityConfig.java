package dev.xmasquiz.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * Stateless token security: no sessions, no CSRF (no cookies to forge), no login form.
 * <p>
 * Authentication happens in {@link BearerTokenAuthenticationFilter}. Authorisation happens on
 * the GraphQL controllers with {@code @PreAuthorize} ({@link EnableMethodSecurity}). URL rules
 * can't do it, because GraphQL serves every operation from a single endpoint
 * ({@code POST /graphql}) and they can't tell {@code createQuiz} from {@code submitAnswer}.
 * <p>
 * When a {@code @PreAuthorize} check fails, Spring for GraphQL reports it as a top-level error
 * with classification {@code UNAUTHORIZED} (anonymous caller) or {@code FORBIDDEN}
 * (authenticated but lacking the role).
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(SecurityProperties.class)
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, TokenAuthenticator authenticator) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .addFilterBefore(new BearerTokenAuthenticationFilter(authenticator), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                // REST endpoints: a failed @PreAuthorize gives 401 without credentials, 403 with
                // the wrong ones. (GraphQL reports these in the response body instead.)
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }
}
