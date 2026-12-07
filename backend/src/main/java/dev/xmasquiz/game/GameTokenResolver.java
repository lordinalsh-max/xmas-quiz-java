package dev.xmasquiz.game;

import dev.xmasquiz.security.GamePrincipal;
import dev.xmasquiz.security.TokenResolver;
import dev.xmasquiz.security.Tokens;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Resolves host and player tokens by looking up their hash. */
@Component
class GameTokenResolver implements TokenResolver {

    private final GameRepository games;
    private final PlayerRepository players;

    GameTokenResolver(GameRepository games, PlayerRepository players) {
        this.games = games;
        this.players = players;
    }

    @Override
    public Optional<GamePrincipal> resolve(String token) {
        var hash = Tokens.hash(token);
        return games.findByHostTokenHash(hash)
                .map(game -> GamePrincipal.host(game.id()))
                .or(() -> players.findByTokenHash(hash).map(p -> GamePrincipal.player(p.gameId(), p.id())));
    }
}
