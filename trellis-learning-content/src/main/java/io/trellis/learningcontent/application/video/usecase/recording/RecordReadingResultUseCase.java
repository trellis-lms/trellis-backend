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
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.video.mapper.TranscriptReadingMapper;
import io.trellis.learningcontent.application.video.port.TranscriptReadingRepository;
import io.trellis.learningcontent.application.video.support.ReadingLinesCheck;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.view.TranscriptReadingView;
import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.ReadingScript;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records the worker's answer to a readings request. Only the first answer moves the request; a
 * replayed or concurrent one, or one of an engine older than the stored lines, gets the current
 * state back.
 */
@Service
@RequiredArgsConstructor
public class RecordReadingResultUseCase {
  private final VideoTranscriptLoader transcriptLoader;
  private final TranscriptReadingRepository readingRepository;
  private final ReadingLinesCheck linesCheck;
  private final ReviewCardRepository reviewCards;
  private final ValidationPipeline<RecordReadingResultCommand> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.VIDEO_TRANSCRIPT_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = VideoPermissions.RECORD)
  @Transactional
  @Observed(name = "video.transcript.readings.record")
  public TranscriptReadingView execute(
      final RequestContext ctx, final String id, final RecordReadingResultCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoTranscript transcript = transcriptLoader.load(id);
    final TranscriptReading current = load(transcript, id);
    final boolean ready = command.outcome() == TranscriptOutcome.READY;
    if (!current.isPending() || ready && current.hasNewerLinesThan(command.engineVersion())) {
      return TranscriptReadingMapper.toTranscriptReadingView(current);
    }

    final Instant now = clock.instant();
    final TranscriptReading next;
    if (ready) {
      // A row exists only for a transcript whose language has readings.
      final ReadingScript script =
          ReadingScript.of(transcript.track().sourceLanguage())
              .orElseThrow(() -> VideoErrors.readingsLanguageUnsupported(id));
      linesCheck.check(command.lines(), transcript.segments(), script);
      next = current.complete(command.engineVersion(), command.lines(), now);
    } else {
      next = current.fail(command.failureCode(), now);
    }

    if (readingRepository.updateIfVersionMatches(next)) {
      if (ready) {
        reviewCards.copyTranscriptReadings(transcript.id());
      }
      return TranscriptReadingMapper.toTranscriptReadingView(next);
    }
    // Lost the race to another answer or a retry: report whatever is stored now.
    return TranscriptReadingMapper.toTranscriptReadingView(load(transcript, id));
  }

  private TranscriptReading load(final VideoTranscript transcript, final String id) {
    return readingRepository
        .find(transcript.id())
        .orElseThrow(() -> VideoErrors.readingsNotFound(id));
  }
}
