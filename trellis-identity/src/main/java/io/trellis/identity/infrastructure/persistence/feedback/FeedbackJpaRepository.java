package io.trellis.identity.infrastructure.persistence.feedback;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeedbackJpaRepository extends JpaRepository<FeedbackEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE user_feedback
             SET state = :state, version = version + 1, updated_at = :updatedAt
           WHERE id = :id
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateStateIfVersionMatches(
      @Param("id") Long id,
      @Param("state") String state,
      @Param("expectedVersion") long expectedVersion,
      @Param("updatedAt") Instant updatedAt);
}
