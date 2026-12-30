package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.api.dto.TranscriptStatus;
import io.trellis.learningcontent.application.video.view.TranslationRequestView;

public final class TranslationRequestMapper {
  private TranslationRequestMapper() {}

  public static TranslationRequestView toTranslationRequestView(
      final long transcriptId, final String targetLanguage) {
    return new TranslationRequestView(
        String.valueOf(transcriptId), targetLanguage, TranscriptStatus.READY, null, null);
  }
}
