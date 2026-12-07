package dev.xmasquiz.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Phase 0 baseline: a stateless API with no sessions, no CSRF and no login form.
 * Every request is allowed for now. Phases 1 and 2 add a bearer-token filter (admin key,
 * host token, player token) and method-level checks on the GraphQL controllers.
 *
 * Why authorise at the method level rather than by URL: GraphQL serves every operation
 * from a single endpoint (POST /graphql), so URL rules can't tell "createQuiz" from
 * "submitAnswer". The checks have to sit on the resolvers.
 */
@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)          // token auth, not cookies
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}
