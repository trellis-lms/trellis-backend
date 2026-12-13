package io.trellis.identity.application.usecase.session;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.SingleSessionProperties;
import io.trellis.identity.application.port.UserSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes one batch of live session rows that no token can reach any more, so the hash indexes read
 * on every request stay proportional to live sessions. The permanent history row of each session
 * stays and is closed as {@code EXPIRED} (ADR 0009). The refresh grace is kept on top of expiry so
 * a rotation racing the deadline still finds its row.
 */
@Service
@RequiredArgsConstructor
public class PurgeExpiredSessionsUseCase {
  private final UserSessionRepository userSessionRepository;
  private final SingleSessionProperties singleSessionProperties;

  @Transactional
  @Observed(name = "identity.purge-expired-sessions")
  public int execute(final RequestContext ctx, final int batchSize) {
    return userSessionRepository.purgeExpiredSessions(
        ctx.requestTime().minus(singleSessionProperties.refreshGrace()), batchSize);
  }
}
