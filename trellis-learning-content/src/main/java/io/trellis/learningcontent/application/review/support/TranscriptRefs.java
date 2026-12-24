package io.trellis.learningcontent.application.review.support;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Checks the optional transcript a saved sentence names: it must be a transcript of that video.
 * Listening without a stored transcript saves without one.
 */
@Component
@RequiredArgsConstructor
public class TranscriptRefs {
  private static final String FIELD = "transcriptId";

  private final VideoTranscriptLoader transcripts;

  public Long idOf(final String transcriptId, final String videoId) {
    if (transcriptId == null || transcriptId.isBlank()) {
      return null;
    }
    final VideoTranscript transcript = transcripts.load(transcriptId);
    final Violations violations = new Violations();
    violations.check(
        transcript.videoId().value().equals(videoId),
        FIELD,
        VideoValidationCodes.MISMATCH,
        "transcriptId does not belong to the video");
    violations.throwIfAny();
    return transcript.id();
  }
}
