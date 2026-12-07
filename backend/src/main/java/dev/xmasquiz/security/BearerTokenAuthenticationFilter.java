package dev.xmasquiz.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates {@code Authorization: Bearer <token>} requests.
 * <p>
 * Phase 1 only knows the admin key, which grants {@code ROLE_ADMIN}. Phase 2 adds host and
 * player tokens. A missing or unknown token is not rejected here: the request continues as
 * anonymous, and each GraphQL operation decides what anonymous callers may do. That's needed
 * because public operations (like joining a game) share the single {@code /graphql} endpoint.
 * <p>
 * Not a {@code @Component}: Spring Boot would also register it as a servlet filter, so it
 * would run twice. It's added to the security filter chain explicitly in {@link SecurityConfig}.
 */
class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final byte[] adminKey;

    BearerTokenAuthenticationFilter(SecurityProperties properties) {
        this.adminKey = properties.adminKey().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            var token = header.substring(BEARER_PREFIX.length()).trim().getBytes(StandardCharsets.UTF_8);
            // Constant-time comparison, so response timing doesn't reveal how much of the key matched.
            if (MessageDigest.isEqual(token, adminKey)) {
                var authentication = UsernamePasswordAuthenticationToken.authenticated(
                        "admin", null, List.of(new SimpleGrantedAuthority(Roles.ADMIN.authority())));
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            }
        }
        chain.doFilter(request, response);
    }
}
