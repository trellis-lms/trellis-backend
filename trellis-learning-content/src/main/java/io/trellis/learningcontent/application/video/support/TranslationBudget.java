package io.trellis.learningcontent.application.video.support;

import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.port.TranslationUsageRepository;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Everything that stops a translation job from being queued because of what it would cost. Call it
 * only when a job is about to be queued, inside the transaction that queues it: a refusal then
 * takes the request with it, and a translation that already exists is never counted.
 */
@Component
@RequiredArgsConstructor
public class TranslationBudget {
  private final TranslationProviderRepository repository;
  private final TranslationUsageRepository usage;
  private final TranslationAvailability availability;

  public void charge(
      final RequestContext ctx, final VideoTranscript transcript, final Instant now) {
    // With no usable provider the job calls nobody, so it costs nothing and counts for nothing.
    if (!availability.isAvailable()) {
      return;
    }
    final long characters =
        transcript.segments().stream().map(TranscriptSegment::text).mapToLong(String::length).sum();
    if (characters > repository.limits().maxTranscriptChars()) {
      throw VideoErrors.translationTooLong(repository.limits().maxTranscriptChars());
    }

    final LocalDate day = LocalDate.ofInstant(now, ZoneOffset.UTC);
    final Instant freedAt = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    ActorIds.userIdOf(ctx.actor())
        .ifPresent(
            userId -> {
              if (!usage.chargePerson(userId, day)) {
                throw VideoErrors.translationDailyLimit(freedAt);
              }
            });
    if (!usage.chargePlatform(day)) {
      throw VideoErrors.translationPlatformLimit(freedAt);
    }
  }
}
