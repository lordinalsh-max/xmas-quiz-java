package dev.xmasquiz.security;

import java.util.Optional;

/**
 * Looks up who a bearer token belongs to. Implemented by the game feature (host and player
 * tokens), so the security package doesn't depend on game persistence.
 */
public interface TokenResolver {

    Optional<GamePrincipal> resolve(String token);
}
