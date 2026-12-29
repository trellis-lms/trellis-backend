package io.trellis.identity.infrastructure.persistence.feedback;

import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.FeedbackRepository;
import io.trellis.identity.domain.feedback.FeedbackState;
import io.trellis.identity.domain.feedback.NewFeedback;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaFeedbackRepository implements FeedbackRepository {
  private final FeedbackJpaRepository rows;

  @Override
  public Long create(final NewFeedback feedback) {
    return rows.save(FeedbackEntityMapper.toFeedbackEntity(feedback)).getId();
  }

  @Override
  public void changeState(
      final Long id,
      final FeedbackState state,
      final long expectedVersion,
      final Instant updatedAt) {
    final int updated =
        rows.updateStateIfVersionMatches(id, state.name(), expectedVersion, updatedAt);
    JdbcSupport.requireUpdated(updated, IdentityAuditActions.FEEDBACK_AGGREGATE_TYPE, id);
  }
}
