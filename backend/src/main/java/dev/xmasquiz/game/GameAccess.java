package dev.xmasquiz.game;

import dev.xmasquiz.security.GamePrincipal;
import dev.xmasquiz.security.Roles;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Game-scoped authorisation rules, called from {@code @PreAuthorize} expressions such as
 * {@code @gameAccess.isHost(#input.gameId())}. A role alone isn't enough: a host token only
 * controls its own game, and a player token only sees its own game.
 * <p>
 * Keeping the rules in a bean (rather than long SpEL strings) makes them readable, reusable
 * from the WebSocket subscription code, and unit-testable.
 */
@Component("gameAccess")
public class GameAccess {

    private final AnswerRepository answers;

    GameAccess(AnswerRepository answers) {
        this.answers = answers;
    }

    public boolean isHost(Long gameId) {
        return isHost(current(), gameId);
    }

    public boolean canView(Long gameId) {
        return canView(current(), gameId);
    }

    /** The host of the answer's game. An unknown answer passes, so the service can say "not found". */
    public boolean isHostOfAnswer(Long answerId) {
        var auth = current();
        return answers.findById(answerId)
                .map(answer -> isHost(auth, answer.gameId()))
                .orElseGet(() -> principal(auth).map(p -> p.role() == Roles.HOST).orElse(false));
    }

    static boolean isHost(Authentication auth, Long gameId) {
        return principal(auth).filter(p -> p.role() == Roles.HOST && p.gameId().equals(gameId)).isPresent();
    }

    /** Admin, or the host or a player of this game. */
    static boolean canView(Authentication auth, Long gameId) {
        var isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> Roles.ADMIN.authority().equals(a.getAuthority()));
        return isAdmin || principal(auth).filter(p -> p.gameId().equals(gameId)).isPresent();
    }

    static Optional<GamePrincipal> currentPrincipal() {
        return principal(current());
    }

    static Optional<GamePrincipal> principal(Authentication auth) {
        return auth != null && auth.getPrincipal() instanceof GamePrincipal p ? Optional.of(p) : Optional.empty();
    }

    private static Authentication current() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
