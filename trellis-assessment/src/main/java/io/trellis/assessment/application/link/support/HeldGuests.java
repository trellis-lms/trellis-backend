package io.trellis.assessment.application.link.support;

import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Holds a guest's row for a teacher's command that depends on whether their details are cleared. It
 * comes before the round's lock, because a guest's own requests take their row first and the round
 * after it.
 */
@Service
@RequiredArgsConstructor
public class HeldGuests {
  private final GuestRepository guestRepository;

  /**
   * Empty when the caller has no such guest in the round, which the command then refuses in its own
   * words; false when the guest's details are cleared.
   */
  public Optional<Boolean> lockDetailsKept(
      final RequestContext ctx, final String roundId, final String guestId) {
    final Long ownerId = Caller.ownerId(ctx);
    return Caller.parseId(roundId)
        .flatMap(
            round ->
                Caller.parseId(guestId)
                    .flatMap(guest -> guestRepository.lockDetailsKept(ownerId, round, guest)));
  }
}
