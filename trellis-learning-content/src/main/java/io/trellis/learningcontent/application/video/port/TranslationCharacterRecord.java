package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

/**
 * One provider's characters of a billing month: {@code used} are spent, {@code reserved} are booked
 * for requests not yet told about. {@code refusedLimit} is the limit a booking was last refused at,
 * null when none was.
 */
public record TranslationCharacterRecord(
    TranslationAiProvider provider, long used, long reserved, Long refusedLimit) {

  /** Used up, or too full for what was last asked under the limit still in force. */
  public boolean capReached(final long limit) {
    return used + reserved >= limit || Long.valueOf(limit).equals(refusedLimit);
  }
}
