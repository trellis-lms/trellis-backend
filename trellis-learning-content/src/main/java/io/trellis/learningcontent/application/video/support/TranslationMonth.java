package io.trellis.learningcontent.application.video.support;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** The month a character limit runs over, named by its first day. */
public final class TranslationMonth {
  // Google bills Cloud Translation, and resets its monthly free characters, by Pacific time; a UTC
  // month would open the next limit hours before Google opens its own.
  private static final ZoneId BILLING_ZONE = ZoneId.of("America/Los_Angeles");

  private TranslationMonth() {}

  public static LocalDate of(final Instant at) {
    return LocalDate.ofInstant(at, BILLING_ZONE).withDayOfMonth(1);
  }
}
