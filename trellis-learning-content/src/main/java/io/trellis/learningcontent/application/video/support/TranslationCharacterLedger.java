package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationReservationState;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRepository;
import io.trellis.learningcontent.application.video.port.TranslationReservationRecord;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * The monthly character limit, which keeps a provider billed by the character from costing money:
 *
 * <ul>
 *   <li>characters are booked before a request is sent, and a booking that would pass the limit is
 *       refused;
 *   <li>a booking is settled (spent) or released (free again) once; repeating either changes
 *       nothing, and so does booking a key twice;
 *   <li>only a request that never left is released, and a booking nobody closes stays counted.
 * </ul>
 *
 * Called inside the caller's transaction.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TranslationCharacterLedger {
  private final TranslationCharacterRepository characters;

  /** False when the limit would be passed, or when the key's booking was already released. */
  public boolean reserve(
      final String key, final TranslationAiProvider provider, final long count, final Instant now) {
    final LocalDate month = TranslationMonth.of(now);
    if (!characters.insertReservation(key, provider, month, count, now)) {
      return characters
          .findReservation(key)
          .filter(found -> found.state() != TranslationReservationState.RELEASED)
          .isPresent();
    }
    if (characters.reserve(provider, month, count)) {
      return true;
    }
    characters.deleteReservation(key);
    characters.markRefused(provider, month);
    return false;
  }

  /** False when there is no open booking of this key. */
  public boolean settle(final String key, final long sent) {
    final Optional<TranslationReservationRecord> booking = characters.findReservation(key);
    if (booking.isEmpty() || !characters.close(key, TranslationReservationState.SETTLED)) {
      return false;
    }
    final TranslationReservationRecord open = booking.get();
    if (sent > open.characters()) {
      log.warn(
          "More characters were sent than booked: provider={} booked={} sent={}",
          open.provider(),
          open.characters(),
          sent);
    }
    characters.move(open.provider(), open.month(), open.characters(), sent);
    return true;
  }

  /** False when there is no open booking of this key, such as one already settled. */
  public boolean release(final String key) {
    final Optional<TranslationReservationRecord> booking = characters.findReservation(key);
    if (booking.isEmpty() || !characters.close(key, TranslationReservationState.RELEASED)) {
      return false;
    }
    final TranslationReservationRecord open = booking.get();
    characters.move(open.provider(), open.month(), open.characters(), 0);
    return true;
  }
}
