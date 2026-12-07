package dev.xmasquiz.quiz;

import java.util.List;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

interface RoundRepository extends ListCrudRepository<Round, Long> {

    List<Round> findByQuizIdOrderByPosition(long quizId);

    @Query("SELECT COALESCE(MAX(position), 0) FROM quiz_round WHERE quiz_id = :quizId")
    int maxPosition(long quizId);

    /** Closes the gap left by a deleted round. Relies on the DEFERRABLE unique constraint. */
    @Modifying
    @Query("UPDATE quiz_round SET position = position - 1 WHERE quiz_id = :quizId AND position > :position")
    void shiftUpAfter(long quizId, int position);
}
