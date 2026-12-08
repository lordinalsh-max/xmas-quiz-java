package dev.xmasquiz.quiz;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

interface QuestionRepository extends ListCrudRepository<QuestionRow, Long> {

    List<QuestionRow> findByRoundIdOrderByPosition(long roundId);

    List<QuestionRow> findByRoundIdInOrderByPosition(Collection<Long> roundIds);

    /** Question counts for many quizzes in one query. Quizzes with no questions are absent. */
    @Query("""
            SELECT r.quiz_id, COUNT(*) AS question_count
            FROM quiz_question q
            JOIN quiz_round r ON r.id = q.round_id
            WHERE r.quiz_id IN (:quizIds)
            GROUP BY r.quiz_id
            """)
    List<QuestionCount> countByQuizIds(Collection<Long> quizIds);

    record QuestionCount(Long quizId, int questionCount) {
    }

    @Query("SELECT COALESCE(MAX(position), 0) FROM quiz_question WHERE round_id = :roundId")
    int maxPosition(long roundId);

    @Query("""
            SELECT COUNT(*)
            FROM quiz_question q
            JOIN quiz_round r ON r.id = q.round_id
            WHERE r.quiz_id = :quizId
            """)
    int countByQuizId(long quizId);

    /** Every question of a quiz in play order: by round position, then question position. */
    @Query("""
            SELECT q.*
            FROM quiz_question q
            JOIN quiz_round r ON r.id = q.round_id
            WHERE r.quiz_id = :quizId
            ORDER BY r.position, q.position
            """)
    List<QuestionRow> findByQuizIdInPlayOrder(long quizId);

    @Modifying
    @Query("UPDATE quiz_question SET position = position - 1 WHERE round_id = :roundId AND position > :position")
    void shiftUpAfter(long roundId, int position);
}
