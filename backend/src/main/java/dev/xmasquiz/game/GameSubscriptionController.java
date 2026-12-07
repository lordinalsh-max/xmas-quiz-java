package dev.xmasquiz.game;

import dev.xmasquiz.security.CallerNotAllowedException;
import dev.xmasquiz.security.WebSocketAuthInterceptor;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Subscriptions over WebSocket (graphql-transport-ws). Each returns a {@link Flux}; Spring for
 * GraphQL sends each element as a {@code next} message.
 * <p>
 * Authorisation is checked here explicitly rather than with {@code @PreAuthorize}: the caller
 * was authenticated once, at {@code connection_init}, and that {@link Authentication} arrives
 * as a GraphQL context value set by {@link WebSocketAuthInterceptor}.
 */
@Controller
class GameSubscriptionController {

    private final GameEventBus bus;
    private final GameService games;

    GameSubscriptionController(GameEventBus bus, GameService games) {
        this.bus = bus;
        this.games = games;
    }

    /** Everything that happens in a game. For its host and players (and the admin). */
    @SubscriptionMapping
    Flux<GameEvent> gameEvents(@Argument long gameId,
                               @ContextValue(name = WebSocketAuthInterceptor.AUTHENTICATION, required = false)
                               Authentication authentication) {
        if (!GameAccess.canView(authentication, gameId)) {
            // Classified like @PreAuthorize failures over HTTP: no token vs the wrong token.
            throw CallerNotAllowedException.of("Only this game's host and players can follow its events",
                    authentication != null);
        }
        return bus.events(gameId);
    }

    /**
     * The current leaderboard straight away, then again whenever it may have changed. Public,
     * so a TV can show it without a token: it only contains names and scores.
     */
    @SubscriptionMapping
    Flux<List<LeaderboardEntry>> leaderboard(@Argument long gameId) {
        return bus.events(gameId)
                .filter(GameEvent::affectsLeaderboard)
                .map(GameEvent::gameId)
                .startWith(gameId)
                // JDBC is blocking: run each read off the emitting thread.
                .concatMap(id -> Mono.fromCallable(() -> games.leaderboard(id)).subscribeOn(Schedulers.boundedElastic()));
    }

    // ---- Event fields: each event carries IDs only; these load the current state ----------

    @SchemaMapping(typeName = "PlayerJoined", field = "game")
    Game playerJoinedGame(GameEvent.PlayerJoined event) {
        return gameOf(event);
    }

    @SchemaMapping(typeName = "PlayerJoined", field = "player")
    Player playerJoinedPlayer(GameEvent.PlayerJoined event) {
        return games.findPlayer(event.playerId()).orElseThrow();
    }

    @SchemaMapping(typeName = "QuestionOpened", field = "game")
    Game questionOpenedGame(GameEvent.QuestionOpened event) {
        return gameOf(event);
    }

    @SchemaMapping(typeName = "AnswerSubmitted", field = "game")
    Game answerSubmittedGame(GameEvent.AnswerSubmitted event) {
        return gameOf(event);
    }

    @SchemaMapping(typeName = "QuestionClosed", field = "game")
    Game questionClosedGame(GameEvent.QuestionClosed event) {
        return gameOf(event);
    }

    @SchemaMapping(typeName = "ScoresUpdated", field = "game")
    Game scoresUpdatedGame(GameEvent.ScoresUpdated event) {
        return gameOf(event);
    }

    @SchemaMapping(typeName = "GameFinished", field = "game")
    Game gameFinishedGame(GameEvent.GameFinished event) {
        return gameOf(event);
    }

    private Game gameOf(GameEvent event) {
        return games.findGame(event.gameId()).orElseThrow();
    }
}
