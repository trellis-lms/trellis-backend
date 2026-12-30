package io.trellis.learningcontent.application.video.usecase.recording;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.TranscriptMapper;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.support.PublicVideoListing;
import io.trellis.learningcontent.application.video.support.TranscriptOutcomes;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.view.TranscriptView;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records the worker's answer for a pending transcript. Only the first answer counts: the worker
 * may replay a request after a crash, or two workers may answer the same one, and every later
 * answer gets the current state back without overwriting it. An answer that names an earlier
 * attempt is refused and writes nothing.
 *
 * <p>When the video has no captions in the asked language, the worker reports the ones it does
 * have. They are kept as the transcript of their own language, shared like any other, and the asked
 * one ends as {@code LANGUAGE_UNAVAILABLE} naming it.
 */
@Service
@RequiredArgsConstructor
public class RecordVideoTranscriptResultUseCase {
  private final VideoTranscriptLoader transcriptLoader;
  private final VideoTranscriptRepository transcriptRepository;
  private final ValidationPipeline<RecordTranscriptResultCommand> validationPipeline;
  private final PublicVideoListing publicVideoListing;
  private final TranscriptOutcomes transcriptOutcomes;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.VIDEO_TRANSCRIPT_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = VideoPermissions.RECORD)
  @Transactional
  @Observed(name = "video.transcript.record")
  public TranscriptView execute(
      final RequestContext ctx, final String id, final RecordTranscriptResultCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoTranscript current = loadAnswered(id, command);
    if (!current.isPending()) {
      return TranscriptMapper.toTranscriptView(current);
    }
    if (command.outcome() == TranscriptOutcome.READY
        && current.language().isAnotherLanguageThan(command.track().sourceLanguage())) {
      return fallBack(ctx, id, current, command);
    }

    final VideoTranscript next =
        command.outcome() == TranscriptOutcome.READY
            ? current.complete(
                command.video(),
                command.track(),
                command.segments(),
                command.translation(),
                command.source(),
                clock.instant())
            : current.fail(
                command.failureCode(),
                command.video(),
                command.availableLanguages(),
                command.source(),
                command.sourcesChangedAt(),
                clock.instant());

    if (transcriptRepository.updateIfVersionMatches(next)) {
      if (next.isReady()) {
        transcriptOutcomes.ready();
        publicVideoListing.transcriptReady(ctx, next, clock.instant());
      } else {
        transcriptOutcomes.failed(next.failureCode());
      }
      return TranscriptMapper.toTranscriptView(next);
    }
    // Lost the race to another answer or a new request: report whatever won.
    return TranscriptMapper.toTranscriptView(loadAnswered(id, command));
  }

  private TranscriptView fallBack(
      final RequestContext ctx,
      final String id,
      final VideoTranscript current,
      final RecordTranscriptResultCommand command) {
    final Instant now = clock.instant();
    final VideoTranscript captions = keepCaptions(ctx, current, command, now);
    final VideoTranscript next =
        current.fallBackTo(captions, command.video(), command.source(), now);
    if (transcriptRepository.updateIfVersionMatches(next)) {
      transcriptOutcomes.failed(next.failureCode());
      return TranscriptMapper.toTranscriptView(next);
    }
    return TranscriptMapper.toTranscriptView(loadAnswered(id, command));
  }

  /** The ready transcript of the reported captions' language, filling it when it has none. */
  private VideoTranscript keepCaptions(
      final RequestContext ctx,
      final VideoTranscript asked,
      final RecordTranscriptResultCommand command,
      final Instant now) {
    final LanguageCode language =
        LanguageCode.ofCaptions(command.track().sourceLanguage()).orElseThrow();
    final VideoTranscript transcript =
        transcriptRepository
            .createIfAbsent(VideoTranscript.draft(asked.videoId(), language, null, now))
            .orElseGet(() -> findExisting(asked, language));
    if (transcript.isReady()) {
      return transcript;
    }
    final VideoTranscript ready =
        transcript.supply(
            command.video(), command.track(), command.segments(), List.of(), command.source(), now);
    if (!transcriptRepository.updateIfVersionMatches(ready)) {
      // Another answer is writing it: whatever that one stored is what everybody reads.
      return findExisting(asked, language);
    }
    transcriptOutcomes.ready();
    publicVideoListing.transcriptReady(ctx, ready, now);
    return ready;
  }

  private VideoTranscript findExisting(final VideoTranscript asked, final LanguageCode language) {
    return transcriptRepository
        .findByRequest(asked.videoId(), language, null)
        .orElseThrow(
            () ->
                new IllegalStateException(
                    LearningContentMessages.TRANSCRIPT_VANISHED_AFTER_CONFLICT));
  }

  /** The transcript, unless a newer attempt than the answered one has been requested since. */
  private VideoTranscript loadAnswered(
      final String id, final RecordTranscriptResultCommand command) {
    final VideoTranscript transcript = transcriptLoader.load(id);
    if (command.attempt() != transcript.attempt()) {
      throw VideoErrors.transcriptResultStale(id);
    }
    return transcript;
  }
}
