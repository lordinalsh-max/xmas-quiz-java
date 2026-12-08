package dev.xmasquiz.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Turns a bearer token into an {@link Authentication}. Shared by the HTTP filter and the
 * WebSocket interceptor (subscriptions send the token in the {@code connection_init} payload,
 * because browsers can't set headers on a WebSocket).
 * <ul>
 *   <li>The admin key gives {@code ROLE_ADMIN}.</li>
 *   <li>A host or player token gives {@code ROLE_HOST} / {@code ROLE_PLAYER}, with a
 *       {@link GamePrincipal} saying which game (and player) it belongs to.</li>
 * </ul>
 */
@Component
public class TokenAuthenticator {

    private final byte[] adminKey;
    private final List<TokenResolver> resolvers;

    TokenAuthenticator(SecurityProperties properties, List<TokenResolver> resolvers) {
        this.adminKey = properties.adminKey().getBytes(StandardCharsets.UTF_8);
        this.resolvers = resolvers;
    }

    public Optional<Authentication> authenticate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        // Constant-time comparison, so response timing doesn't reveal how much of the key matched.
        if (MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), adminKey)) {
            return Optional.of(UsernamePasswordAuthenticationToken.authenticated(
                    "admin", null, List.of(new SimpleGrantedAuthority(Roles.ADMIN.authority()))));
        }
        return resolvers.stream()
                .flatMap(resolver -> resolver.resolve(token).stream())
                .findFirst()
                .map(principal -> UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, List.of(new SimpleGrantedAuthority(principal.role().authority()))));
    }

    /** Extracts the token from an {@code Authorization: Bearer <token>} value. */
    public static Optional<String> bearerToken(Object headerValue) {
        if (headerValue instanceof String header && header.startsWith("Bearer ")) {
            return Optional.of(header.substring("Bearer ".length()).trim());
        }
        return Optional.empty();
    }
}
