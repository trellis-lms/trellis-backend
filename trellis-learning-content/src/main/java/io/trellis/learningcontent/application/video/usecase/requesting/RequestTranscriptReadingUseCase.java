package io.trellis.learningcontent.application.video.usecase.requesting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.event.VideoTranscriptReadingsRequestedV1;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.TranscriptReadingMapper;
import io.trellis.learningcontent.application.video.port.TranscriptReadingRepository;
import io.trellis.learningcontent.application.video.support.ReadingEngineVersion;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.support.WorkerRequestRetryPolicy;
import io.trellis.learningcontent.application.video.view.TranscriptReadingView;
import io.trellis.learningcontent.domain.video.model.TranscriptReading;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.ReadingScript;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asks for the readings of a ready Japanese or Simplified Chinese transcript. Stored readings of
 * the current engine version answer at once; otherwise one request per transcript is shared by
 * every caller, and a new one, or one that is due again, asks the worker through {@code
 * video.transcript.readings.requested} in the same transaction.
 *
 * <p>Requires a signed-in caller with {@code video-study:use} and the {@code videoTranscripts}
 * release flag.
 */
@Service
@RequiredArgsConstructor
public class RequestTranscriptReadingUseCase {
  private final VideoTranscriptLoader transcriptLoader;
  private final TranscriptReadingRepository readingRepository;
  private final ReadingEngineVersion engineVersion;
  private final WorkerRequestRetryPolicy retryPolicy;
  private final OutboxWriter outboxWriter;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.transcript.readings.request")
  public TranscriptReadingView execute(final RequestContext ctx, final String id) {
    final VideoTranscript transcript = transcriptLoader.load(id);
    if (!transcript.isReady() || transcript.segments().isEmpty()) {
      throw VideoErrors.transcriptNotReady(id);
    }
    if (ReadingScript.of(transcript.track().sourceLanguage()).isEmpty()) {
      throw VideoErrors.readingsLanguageUnsupported(id);
    }

    final Instant now = clock.instant();
    final int currentVersion = engineVersion.current();
    final Optional<TranscriptReading> created =
        readingRepository.createIfAbsent(
            TranscriptReading.pending(transcript.id(), currentVersion, now));
    if (created.isPresent()) {
      requestWork(ctx, transcript, created.get());
      return TranscriptReadingMapper.toTranscriptReadingView(created.get());
    }

    final TranscriptReading existing = findExisting(transcript);
    if (!retryPolicy.isDue(existing, currentVersion, now)) {
      return TranscriptReadingMapper.toTranscriptReadingView(existing);
    }
    final TranscriptReading retried = existing.request(currentVersion, now);
    if (readingRepository.updateIfVersionMatches(retried)) {
      requestWork(ctx, transcript, retried);
      return TranscriptReadingMapper.toTranscriptReadingView(retried);
    }
    // Another caller queued the retry first; its event is the one the worker answers.
    return TranscriptReadingMapper.toTranscriptReadingView(findExisting(transcript));
  }

  private TranscriptReading findExisting(final VideoTranscript transcript) {
    return readingRepository
        .find(transcript.id())
        .orElseThrow(
            () ->
                new IllegalStateException(LearningContentMessages.READING_VANISHED_AFTER_CONFLICT));
  }

  private void requestWork(
      final RequestContext ctx, final VideoTranscript transcript, final TranscriptReading reading) {
    final VideoTranscriptReadingsRequestedV1 event =
        new VideoTranscriptReadingsRequestedV1(
            String.valueOf(transcript.id()),
            transcript.track().sourceLanguage(),
            reading.requestedAt());
    outboxWriter.append(
        ctx,
        OutboxMessage.of(
                VideoTranscriptReadingsRequestedV1.EVENT_TYPE,
                TranscriptReading.AGGREGATE_TYPE,
                String.valueOf(reading.id()),
                event)
            .withVersion(VideoTranscriptReadingsRequestedV1.EVENT_VERSION));
  }
}
