package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.dto.TranslationFailureCode;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.policy.WorkerRequestDue;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * A request for the server to translate one ready transcript into one language. The worker moves it
 * out of {@code PENDING} once per attempt; the translation itself is a {@link
 * TranscriptTranslation}. Every failure is transient (a provider outage, missing configuration, an
 * unusable answer), so a failed request may be asked again: after the retry delay and only a few
 * times a UTC day, because each attempt can cost money. A request nothing was spent on ({@code
 * NOT_CONFIGURED}) may be asked again as soon as a provider is usable.
 *
 * @param id null before it is saved
 * @param failureCode set exactly when the request failed
 * @param completedAt set once the worker answered
 */
public record TranslationRequest(
    Long id,
    long transcriptId,
    LanguageCode targetLanguage,
    TranscriptStatus status,
    TranslationFailureCode failureCode,
    Instant requestedAt,
    Instant completedAt,
    long version,
    LocalDate attemptsDay,
    int attempts) {
  public static final String AGGREGATE_TYPE = "VideoTranslationRequest";
  private static final long FIRST_VERSION = 1;

  public TranslationRequest {
    Checks.notNull(targetLanguage, LearningContentMessages.Fields.TARGET_LANGUAGE);
    Checks.notNull(status, LearningContentMessages.Fields.STATUS);
    Checks.notNull(requestedAt, LearningContentMessages.Fields.REQUESTED_AT);
    Checks.notNull(attemptsDay, LearningContentMessages.Fields.REQUESTED_AT);
    if ((status == TranscriptStatus.FAILED) != (failureCode != null)) {
      throw new IllegalArgumentException(LearningContentMessages.FAILURE_CODE_MISMATCH);
    }
  }

  public static TranslationRequest pending(
      final long transcriptId, final LanguageCode targetLanguage, final Instant now) {
    return new TranslationRequest(
        null,
        transcriptId,
        targetLanguage,
        TranscriptStatus.PENDING,
        null,
        now,
        null,
        FIRST_VERSION,
        dayOf(now),
        1);
  }

  private static LocalDate dayOf(final Instant instant) {
    return LocalDate.ofInstant(instant, ZoneOffset.UTC);
  }

  public boolean isPending() {
    return status == TranscriptStatus.PENDING;
  }

  /**
   * A failure old enough to try again, or a pending request whose event got no answer in time,
   * while today's attempts last. One that cost nothing waits only for a usable provider.
   */
  public boolean isDue(
      final Instant now,
      final Duration retryDelay,
      final Duration pendingTimeout,
      final int maxAttemptsPerDay,
      final boolean providerUsable) {
    if (failureCode == TranslationFailureCode.NOT_CONFIGURED) {
      return providerUsable;
    }
    return attemptsOn(dayOf(now)) < maxAttemptsPerDay
        && WorkerRequestDue.isDue(
            status, requestedAt, completedAt, now, retryDelay, pendingTimeout);
  }

  /** From when a failed request that may not be asked again yet may be; null otherwise. */
  public Instant retryAt(
      final Instant now, final Duration retryDelay, final int maxAttemptsPerDay) {
    if (status != TranscriptStatus.FAILED || failureCode == TranslationFailureCode.NOT_CONFIGURED) {
      return null;
    }
    final Instant earliest =
        attemptsOn(dayOf(now)) < maxAttemptsPerDay
            ? completedAt.plus(retryDelay)
            : dayOf(now).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    return earliest.isAfter(now) ? earliest : null;
  }

  private int attemptsOn(final LocalDate day) {
    return day.equals(attemptsDay) ? attempts : 0;
  }

  /**
   * A new attempt. Every transition moves the version by one; the store checks the previous one.
   */
  public TranslationRequest retry(final Instant now) {
    if (status == TranscriptStatus.READY) {
      throw new IllegalStateException(LearningContentMessages.READY_TRANSLATION_REQUESTED);
    }
    return nextAttempt(now);
  }

  /**
   * Asks a {@code READY} request again, for when what is stored under it is still a browser's
   * translation and not the server's.
   */
  public TranslationRequest reopen(final Instant now) {
    if (status != TranscriptStatus.READY) {
      throw new IllegalStateException(LearningContentMessages.TRANSLATION_REQUEST_NOT_READY);
    }
    return nextAttempt(now);
  }

  private TranslationRequest nextAttempt(final Instant now) {
    final LocalDate day = dayOf(now);
    // An attempt that cost nothing is replaced, not added to.
    final int next =
        failureCode == TranslationFailureCode.NOT_CONFIGURED
            ? Math.max(attemptsOn(day), 1)
            : attemptsOn(day) + 1;
    return new TranslationRequest(
        id,
        transcriptId,
        targetLanguage,
        TranscriptStatus.PENDING,
        null,
        now,
        null,
        version + 1,
        day,
        next);
  }

  public TranslationRequest complete(final Instant now) {
    requirePending();
    return new TranslationRequest(
        id,
        transcriptId,
        targetLanguage,
        TranscriptStatus.READY,
        null,
        requestedAt,
        now,
        version + 1,
        attemptsDay,
        attempts);
  }

  public TranslationRequest fail(final TranslationFailureCode code, final Instant now) {
    requirePending();
    Checks.notNull(code, LearningContentMessages.Fields.CODE);
    return new TranslationRequest(
        id,
        transcriptId,
        targetLanguage,
        TranscriptStatus.FAILED,
        code,
        requestedAt,
        now,
        version + 1,
        attemptsDay,
        attempts);
  }

  private void requirePending() {
    if (!isPending()) {
      throw new IllegalStateException(LearningContentMessages.TRANSLATION_REQUEST_NOT_PENDING);
    }
  }
}
