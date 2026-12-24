package io.trellis.learningcontent.application.video.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.TranscriptReadingMapper;
import io.trellis.learningcontent.application.video.port.TranscriptReadingRepository;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.view.TranscriptReadingView;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stored readings of a transcript and where their computation stands, polled after asking. */
@Service
@RequiredArgsConstructor
public class GetTranscriptReadingUseCase {
  private final VideoTranscriptLoader transcriptLoader;
  private final TranscriptReadingRepository readingRepository;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional(readOnly = true)
  @Observed(name = "video.transcript.readings.get")
  public TranscriptReadingView execute(final RequestContext ctx, final String id) {
    final VideoTranscript transcript = transcriptLoader.load(id);
    return readingRepository
        .find(transcript.id())
        .map(TranscriptReadingMapper::toTranscriptReadingView)
        .orElseThrow(() -> VideoErrors.readingsNotFound(id));
  }
}
