package io.trellis.assessment.application.livechallenge.usecase.connecting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.livechallenge.port.LiveTicketStore;
import io.trellis.assessment.application.livechallenge.support.LiveTickets;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The handshake's side of a ticket: taken once, whoever presents it is its holder. */
@Service
@RequiredArgsConstructor
public class ConsumeLiveTicketUseCase {
  private final LiveTicketStore store;
  private final LiveTickets tickets;
  private final Clock clock;

  @Transactional
  @Observed(name = "live-challenge.ticket-consume")
  public Optional<LiveTicketStore.Holder> execute(
      final RequestContext ctx, final Long challengeId, final String ticket) {
    return store.consume(tickets.hashOf(ticket), challengeId, clock.instant());
  }
}
