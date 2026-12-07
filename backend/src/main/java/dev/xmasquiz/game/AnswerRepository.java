package dev.xmasquiz.game;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.ListCrudRepository;

interface AnswerRepository extends ListCrudRepository<Answer, Long> {

    Optional<Answer> findByPlayerIdAndQuestionId(long playerId, long questionId);

    boolean existsByPlayerIdAndQuestionId(long playerId, long questionId);

    List<Answer> findByGameIdAndQuestionIdOrderBySubmittedAt(long gameId, long questionId);

    List<Answer> findByGameIdOrderBySubmittedAt(long gameId);

    int countByGameIdAndQuestionId(long gameId, long questionId);
}
