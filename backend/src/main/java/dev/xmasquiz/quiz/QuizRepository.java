package dev.xmasquiz.quiz;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

interface QuizRepository extends ListCrudRepository<Quiz, Long> {

    /** Derived query: Spring Data builds the SQL from the method name. */
    List<Quiz> findAllByOrderByUpdatedAtDesc();

    /**
     * Bumps {@code updated_at} when a round or question changes. It's a direct UPDATE that
     * deliberately doesn't increment the version, so editing a question doesn't make a
     * concurrent edit of the quiz title fail.
     */
    @Modifying
    @Query("UPDATE quiz SET updated_at = :now WHERE id = :quizId")
    void touch(long quizId, OffsetDateTime now);
}
