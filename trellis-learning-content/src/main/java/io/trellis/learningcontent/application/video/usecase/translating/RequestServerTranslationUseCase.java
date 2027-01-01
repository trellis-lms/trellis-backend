package io.trellis.learningcontent.application.video.usecase.translating;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.event.VideoTranscriptTranslationRequestedV1;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.TranscriptMapper;
import io.trellis.learningcontent.application.video.mapper.TranslationRequestMapper;
import io.trellis.learningcontent.application.video.port.TranscriptTranslationRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.port.TranslationRequestRepository;
import io.trellis.learningcontent.application.video.support.TranslationBudget;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.support.WorkerRequestRetryPolicy;
import io.trellis.learningcontent.application.video.view.TranslationRequestView;
import io.trellis.learningcontent.domain.video.model.TranscriptTranslation;
import io.trellis.learningcontent.domain.video.model.TranslationRequest;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asks the server to translate a ready transcript, for browsers without an on-device translator and
 * for words worth learning. A stored server translation answers at once; a browser's does not, and
 * the server's later replaces it. One request per transcript and language is shared by every
 * caller. A new one, a ready one that left only a browser's translation, or a failed or stale one
 * old enough to retry, asks the worker through {@code video.transcript.translation.requested} in
 * the same transaction; only a queued one is counted against the daily and length limits.
 *
 * <p>Requires a signed-in caller with {@code video-study:use} and the {@code videoTranscripts}
 * release flag; each job translates a transcript once for everyone.
 */
@Service
@RequiredArgsConstructor
public class RequestServerTranslationUseCase {
  static final String FIELD_TARGET = "targetLanguage";
  static final String SAME_AS_SOURCE = "SAME_AS_SOURCE";

  private final VideoTranscriptLoader transcriptLoader;
  private final TranscriptTranslationRepository translationRepository;
  private final TranslationRequestRepository requestRepository;
  private final ValidationPipeline<RequestServerTranslationCommand> validationPipeline;
  private final WorkerRequestRetryPolicy retryPolicy;
  private final TranslationProviderRepository providerRepository;
  private final TranslationBudget budget;
  private final OutboxWriter outboxWriter;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.transcript.translation.request")
  public TranslationRequestView execute(
      final RequestContext ctx, final String id, final RequestServerTranslationCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoTranscript transcript = transcriptLoader.load(id);
    if (!transcript.isReady()) {
      throw VideoErrors.transcriptNotReady(id);
    }
    final LanguageCode target = new LanguageCode(command.targetLanguage());
    final Violations violations = new Violations();
    violations.check(
        !target.equals(transcript.language()),
        FIELD_TARGET,
        SAME_AS_SOURCE,
        "targetLanguage must differ from the transcript's language");
    violations.throwIfAny();

    final Optional<TranscriptTranslation> stored =
        translationRepository.find(transcript.id(), target);
    if (stored.filter(TranscriptTranslation::isServerMade).isPresent()) {
      return TranslationRequestMapper.toTranslationRequestView(transcript.id(), target.value());
    }

    if (!providerRepository.routing().allowsServer()) {
      throw VideoErrors.translationServerOff();
    }

    final Instant now = clock.instant();
    final Optional<TranslationRequest> created =
        requestRepository.createIfAbsent(TranslationRequest.pending(transcript.id(), target, now));
    if (created.isPresent()) {
      budget.charge(ctx, transcript, now);
      requestWork(ctx, transcript, created.get());
      return view(created.get(), now);
    }

    final TranslationRequest existing = findExisting(transcript, target);
    final boolean leftBrowsers = existing.status() == TranscriptStatus.READY && stored.isPresent();
    if (!leftBrowsers && !retryPolicy.isDue(existing, now)) {
      return view(existing, now);
    }
    final TranslationRequest retried = leftBrowsers ? existing.reopen(now) : existing.retry(now);
    if (requestRepository.updateIfVersionMatches(retried)) {
      budget.charge(ctx, transcript, now);
      requestWork(ctx, transcript, retried);
      return view(retried, now);
    }
    // Another caller queued the retry first; its event is the one the worker answers.
    return view(findExisting(transcript, target), now);
  }

  private TranslationRequestView view(final TranslationRequest request, final Instant now) {
    return TranscriptMapper.toTranslationRequestView(request, retryPolicy.retryAt(request, now));
  }

  private TranslationRequest findExisting(
      final VideoTranscript transcript, final LanguageCode target) {
    return requestRepository
        .find(transcript.id(), target)
        .orElseThrow(
            () ->
                new IllegalStateException(
                    LearningContentMessages.TRANSLATION_REQUEST_VANISHED_AFTER_CONFLICT));
  }

  private void requestWork(
      final RequestContext ctx,
      final VideoTranscript transcript,
      final TranslationRequest request) {
    final VideoTranscriptTranslationRequestedV1 event =
        new VideoTranscriptTranslationRequestedV1(
            String.valueOf(transcript.id()),
            transcript.language().value(),
            request.targetLanguage().value(),
            request.requestedAt());
    outboxWriter.append(
        ctx,
        OutboxMessage.of(
                VideoTranscriptTranslationRequestedV1.EVENT_TYPE,
                TranslationRequest.AGGREGATE_TYPE,
                String.valueOf(request.id()),
                event)
            .withVersion(VideoTranscriptTranslationRequestedV1.EVENT_VERSION));
  }
}
