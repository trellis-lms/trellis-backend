package io.trellis.learningcontent.application.video.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.TranscriptMapper;
import io.trellis.learningcontent.application.video.mapper.TranslationRequestMapper;
import io.trellis.learningcontent.application.video.port.TranscriptTranslationRepository;
import io.trellis.learningcontent.application.video.support.TranslationRequestLoader;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.support.WorkerRequestRetryPolicy;
import io.trellis.learningcontent.application.video.view.TranslationRequestView;
import io.trellis.learningcontent.domain.video.model.TranscriptTranslation;
import io.trellis.learningcontent.domain.video.model.TranslationRequest;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Where a server translation stands, polled by the client after asking. It follows the worker: a
 * stored server translation is {@code READY}, while a browser's neither ends the wait nor counts as
 * asked, so a client goes on to ask the server.
 */
@Service
@RequiredArgsConstructor
public class GetTranslationRequestUseCase {
  private final VideoTranscriptLoader transcriptLoader;
  private final TranscriptTranslationRepository translationRepository;
  private final TranslationRequestLoader requestLoader;
  private final WorkerRequestRetryPolicy retryPolicy;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional(readOnly = true)
  @Observed(name = "video.transcript.translation.request.get")
  public TranslationRequestView execute(
      final RequestContext ctx, final String id, final String language) {
    final VideoTranscript transcript = transcriptLoader.load(id);
    if (LanguageCode.isSupported(language)
        && translationRepository
            .find(transcript.id(), new LanguageCode(language))
            .filter(TranscriptTranslation::isServerMade)
            .isPresent()) {
      return TranslationRequestMapper.toTranslationRequestView(transcript.id(), language);
    }
    final TranslationRequest request = requestLoader.load(transcript, language);
    return TranscriptMapper.toTranslationRequestView(
        request, retryPolicy.retryAt(request, clock.instant()));
  }
}
