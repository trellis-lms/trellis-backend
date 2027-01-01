package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationReservationState;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * The characters sent to providers billed by them. Every change is one conditional statement, so
 * concurrent callers queue on the row and nothing is read and then written back.
 */
public interface TranslationCharacterRepository {
  /**
   * @return false when a booking with this key exists already, which then stands
   */
  boolean insertReservation(
      String key,
      TranslationAiProvider provider,
      LocalDate month,
      long characters,
      Instant reservedAt);

  Optional<TranslationReservationRecord> findReservation(String key);

  /** Forgets a booking that was refused, so the same key may be tried again. */
  void deleteReservation(String key);

  /**
   * Adds to the month's reserved characters only while spent and reserved stay within the
   * provider's limit, read in the same statement.
   *
   * @return false when nothing was added
   */
  boolean reserve(TranslationAiProvider provider, LocalDate month, long characters);

  void markRefused(TranslationAiProvider provider, LocalDate month);

  /**
   * Moves a booking out of {@code RESERVED}.
   *
   * @return false when it was not in that state, so nothing may be counted for this call
   */
  boolean close(String key, TranslationReservationState state);

  /** Takes {@code reserved} off the reserved characters and adds {@code used} to the spent ones. */
  void move(TranslationAiProvider provider, LocalDate month, long reserved, long used);

  List<TranslationCharacterRecord> characters(LocalDate month);
}
