package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import io.trellis.learningcontent.domain.video.model.TranslationRequest;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * When asking again queues another translation or readings attempt. Shares the transcript timings:
 * all wait on the same kind of upstream (a provider outage, a lost event).
 */
@Component
@RequiredArgsConstructor
public class WorkerRequestRetryPolicy {
  private final TranslationAvailability translationAvailability;

  @Value("${trellis.video.transcript.retry-delay:PT15M}")
  private Duration retryDelay;

  @Value("${trellis.video.transcript.pending-timeout:PT30M}")
  private Duration pendingTimeout;

  @Value("${trellis.video.transcript.translation-attempts-per-day:3}")
  private int translationAttemptsPerDay;

  public boolean isDue(final TranslationRequest request, final Instant now) {
    return request.isDue(
        now,
        retryDelay,
        pendingTimeout,
        translationAttemptsPerDay,
        translationAvailability.isAvailable());
  }

  /** From when a failed translation that may not be asked again yet may be; null otherwise. */
  public Instant retryAt(final TranslationRequest request, final Instant now) {
    return request.retryAt(now, retryDelay, translationAttemptsPerDay);
  }

  public boolean isDue(
      final TranscriptReading reading, final int currentEngineVersion, final Instant now) {
    return reading.isDue(currentEngineVersion, now, retryDelay, pendingTimeout);
  }
}
