package dev.xmasquiz.game;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * Fans game events out to GraphQL subscribers, one in-memory multicast sink per game.
 * <ul>
 *   <li>{@code @TransactionalEventListener}: events are only pushed after the transaction
 *       commits, so a subscriber that reacts by querying never sees uncommitted (or
 *       rolled-back) state.</li>
 *   <li>{@code directBestEffort}: a slow subscriber drops events instead of slowing everyone
 *       down. Clients treat events as "something changed" and re-read state, so a dropped
 *       event costs freshness, not correctness.</li>
 *   <li>Sinks aren't thread-safe for concurrent emits; the busy-looping failure handler
 *       retries briefly when two answers commit at the same instant.</li>
 * </ul>
 * Limitation: in-memory means a single app instance. Scaling out would need a shared broker
 * (Postgres LISTEN/NOTIFY, Redis pub/sub or Kafka) feeding each instance's sinks (ADR-012).
 */
@Component
class GameEventBus {

    private static final Sinks.EmitFailureHandler RETRY_BRIEFLY = Sinks.EmitFailureHandler.busyLooping(Duration.ofMillis(100));

    private final Map<Long, Sinks.Many<GameEvent>> sinks = new ConcurrentHashMap<>();

    @TransactionalEventListener(fallbackExecution = true)
    void publish(GameEvent event) {
        var sink = sinkFor(event.gameId());
        sink.emitNext(event, RETRY_BRIEFLY);
        if (event instanceof GameEvent.GameFinished) {
            sink.emitComplete(RETRY_BRIEFLY);   // ends every subscription to this game
            sinks.remove(event.gameId());
        }
    }

    Flux<GameEvent> events(long gameId) {
        return sinkFor(gameId).asFlux();
    }

    private Sinks.Many<GameEvent> sinkFor(long gameId) {
        return sinks.computeIfAbsent(gameId, id -> Sinks.many().multicast().directBestEffort());
    }
}
