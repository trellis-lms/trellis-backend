package io.trellis.learningcontent.application.video.usecase.reading;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How long the oldest transcript a learner is still waiting for has been pending; zero when none
 * is. A request older than {@link #HORIZON} lost its event for good: it is left to the dead-letter
 * alert instead of being reported for ever.
 */
@Service
@RequiredArgsConstructor
public class GetOldestPendingTranscriptWaitUseCase {
  static final Duration HORIZON = Duration.ofDays(1);

  private final VideoTranscriptRepository transcriptRepository;

  @Transactional(readOnly = true)
  public Duration execute(final RequestContext ctx) {
    return transcriptRepository
        .oldestPendingRequestedAfter(ctx.requestTime().minus(HORIZON))
        .map(since -> Duration.between(since, ctx.requestTime()))
        .orElse(Duration.ZERO);
  }
}
