package io.trellis.learningcontent.application.video.support;

import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.application.video.port.TranscriptRequestUsageRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The daily number of new transcripts one person may have queued, counted by UTC day like the
 * source caps. Call it only when work is queued, inside the transaction that queues it: a refusal
 * then takes the new request with it, and a transcript that already exists is never counted.
 */
@Component
@RequiredArgsConstructor
public class TranscriptRequestLimit {
  private final TranscriptRequestUsageRepository usage;

  public void charge(final RequestContext ctx, final Instant now) {
    ActorIds.userIdOf(ctx.actor())
        .ifPresent(
            userId -> {
              if (!usage.charge(userId, LocalDate.ofInstant(now, ZoneOffset.UTC))) {
                throw VideoErrors.transcriptDailyLimit();
              }
            });
  }
}
