package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * When a new request queues another attempt: after a transient failure has been replayed for the
 * retry delay, when a pending request has had no answer for the pending timeout, or when the
 * caption sources changed since a failure. Attempts start only on a request, so a policy change
 * never sets off a wave of paid calls.
 */
@Component
@RequiredArgsConstructor
public class TranscriptRetryPolicy {
  private final CaptionSourceRepository captionSources;

  @Value("${trellis.video.transcript.retry-delay:PT15M}")
  private Duration retryDelay;

  @Value("${trellis.video.transcript.pending-timeout:PT30M}")
  private Duration pendingTimeout;

  public boolean isDue(final VideoTranscript transcript, final Instant now) {
    return transcript.canRetry(now, retryDelay)
        || transcript.isStalePending(now, pendingTimeout)
        || (transcript.isFailed() && transcript.failedBefore(captionSources.changedAt()));
  }
}
