package io.trellis.learningcontent.application.video.usecase.recording;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.TranscriptMapper;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.support.PublicVideoListing;
import io.trellis.learningcontent.application.video.support.TranscriptOutcomes;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.view.TranscriptView;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records the worker's answer for a pending transcript. Only the first answer counts: the worker
 * may replay a request after a crash, or two workers may answer the same one, and every later
 * answer gets the current state back without overwriting it. An answer that names an earlier
 * attempt is refused and writes nothing.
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
