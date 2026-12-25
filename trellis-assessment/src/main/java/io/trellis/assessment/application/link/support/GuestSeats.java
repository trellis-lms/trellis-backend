package io.trellis.assessment.application.link.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.id.ShortCode;
import io.trellis.platform.security.crypto.OpaqueKeys;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Who a guest is: the code of the link plus the key they were given. A key opens nothing behind
 * another code, so a guest who follows a new code is a new person. The guest use cases carry no
 * {@code @RequiresPermission}: the caller has no account and no role, and this is their whole
 * authority, which reaches one seat of one round.
 */
@Service
@RequiredArgsConstructor
public class GuestSeats {
  /** How stale the last visit may grow before it is written again; autosave comes every second. */
  private static final Duration SEEN_EVERY = Duration.ofHours(1);

  private final GuestRepository guestRepository;
  private final RoundClock clock;

  /** Empty for a missing, wrong or cleared key, and for another code's. */
  public Optional<Guest> find(final String code, final String key) {
    if (key == null || key.isBlank()) {
      return Optional.empty();
    }
    final Optional<Guest> found =
        ShortCode.parse(code).flatMap(wanted -> guestRepository.find(OpaqueKeys.hash(key), wanted));
    final Instant now = clock.now();
    found
        .filter(guest -> guest.lastSeenAt().isBefore(now.minus(SEEN_EVERY)))
        .ifPresent(guest -> guestRepository.seen(guest.id(), now));
    return found;
  }

  /** The guest, or the answer of every link that leads nowhere. */
  public Guest require(final String code, final String key) {
    return find(code, key).orElseThrow(AssessmentErrors::examLinkNotFound);
  }
}
