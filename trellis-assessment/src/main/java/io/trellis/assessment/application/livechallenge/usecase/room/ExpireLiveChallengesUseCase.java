package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.application.livechallenge.port.LiveTicketStore;
import io.trellis.assessment.application.livechallenge.support.LiveRoomExpiry;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ends abandoned rooms no process holds, and drops tickets nobody used. */
@Service
@RequiredArgsConstructor
public class ExpireLiveChallengesUseCase {
  private final LiveRoomExpiry expiry;
  private final LiveTicketStore tickets;
  private final Clock clock;

  @Transactional
  public void execute(final RequestContext ctx, final Collection<Long> held) {
    expiry.expire(null, held);
    tickets.purgeExpired(clock.instant());
  }
}
