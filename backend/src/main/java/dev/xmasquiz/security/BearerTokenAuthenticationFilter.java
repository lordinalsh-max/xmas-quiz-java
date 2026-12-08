package dev.xmasquiz.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates {@code Authorization: Bearer <token>} requests with {@link TokenAuthenticator}.
 * <p>
 * A missing or unknown token is not rejected here: the request continues as anonymous, and
 * each GraphQL operation decides what anonymous callers may do. That's needed because public
 * operations (like joining a game) share the single {@code /graphql} endpoint.
 * <p>
 * Not a {@code @Component}: Spring Boot would also register it as a servlet filter, so it
 * would run twice. It's added to the security filter chain explicitly in {@link SecurityConfig}.
 */
class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private final TokenAuthenticator authenticator;

    BearerTokenAuthenticationFilter(TokenAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        TokenAuthenticator.bearerToken(request.getHeader(HttpHeaders.AUTHORIZATION))
                .flatMap(authenticator::authenticate)
                .ifPresent(authentication -> {
                    var context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);
                });
        chain.doFilter(request, response);
    }
}
