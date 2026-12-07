package dev.xmasquiz.game;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Closes questions whose time is up, so a game moves on even if the host forgets.
 * <p>
 * Polling once a second is simple and survives restarts (the deadline is in the database).
 * Each game is closed in its own transaction. If the host closes it at the same moment, the
 * {@code @Version} check makes one of the two updates fail, and that's fine: it's closed.
 * With several app instances, each would poll; the version check keeps that safe too.
 */
@Component
class QuestionDeadlineScheduler {

    private static final Logger log = LoggerFactory.getLogger(QuestionDeadlineScheduler.class);

    private final GameService games;

    QuestionDeadlineScheduler(GameService games) {
        this.games = games;
    }

    @Scheduled(fixedDelayString = "${xmasquiz.game.deadline-check-interval:1s}")
    void closeExpiredQuestions() {
        for (var gameId : games.gamesWithExpiredQuestions()) {
            try {
                games.closeQuestion(gameId);
            } catch (OptimisticLockingFailureException e) {
                log.debug("Game {} changed while closing its question; skipping", gameId);
            }
        }
    }
}
