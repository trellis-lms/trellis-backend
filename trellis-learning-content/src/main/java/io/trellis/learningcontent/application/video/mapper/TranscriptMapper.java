package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.TranscriptView;
import io.trellis.learningcontent.application.video.view.TranslationRequestView;
import io.trellis.learningcontent.application.video.view.TranslationView;
import io.trellis.learningcontent.application.video.view.TranslationWordView;
import io.trellis.learningcontent.domain.video.model.TranscriptTranslation;
import io.trellis.learningcontent.domain.video.model.TranslationRequest;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import java.time.Instant;
import java.util.List;

/** Maps the transcript aggregate and its translations to their REST representations. */
public final class TranscriptMapper {
  private TranscriptMapper() {}

  public static TranscriptView toTranscriptView(final VideoTranscript transcript) {
    return toTranscriptView(transcript, List.of());
  }

  public static TranscriptView toTranscriptView(
      final VideoTranscript transcript, final List<String> availableTranslations) {
    return new TranscriptView(
        String.valueOf(transcript.id()),
        transcript.status(),
        transcript.failureCode(),
        transcript.videoId().value(),
        transcript.language().value(),
        transcript.translateTo() == null ? null : transcript.translateTo().value(),
        transcript.video() == null
            ? null
            : new TranscriptView.VideoInfo(
                transcript.video().title(), transcript.video().channelName()),
        transcript.track() == null
            ? null
            : new TranscriptView.Track(
                transcript.track().kind(),
                transcript.track().sourceLanguage(),
                transcript.track().kindKnown()),
        segments(transcript.segments()),
        segments(transcript.translation()),
        transcript.requestedAt(),
        transcript.completedAt(),
        List.copyOf(availableTranslations),
        transcript.availableLanguages(),
        transcript.fallbackTranscriptId() == null
            ? null
            : String.valueOf(transcript.fallbackTranscriptId()));
  }

  public static TranslationView toTranslationView(final TranscriptTranslation translation) {
    return new TranslationView(
        String.valueOf(translation.transcriptId()),
        translation.targetLanguage().value(),
        translation.engine(),
        segments(translation.segments()),
        translation.words().stream()
            .map(w -> new TranslationWordView(w.word(), w.meaning(), w.lineIndex()))
            .toList(),
        translation.createdAt());
  }

  private static List<TranscriptView.Segment> segments(final List<TranscriptSegment> source) {
    return source.stream()
        .map(s -> new TranscriptView.Segment(s.startMs(), s.endMs(), s.text()))
        .toList();
  }

  public static TranslationRequestView toTranslationRequestView(
      final TranslationRequest request, final Instant retryAt) {
    return new TranslationRequestView(
        String.valueOf(request.transcriptId()),
        request.targetLanguage().value(),
        request.status(),
        request.failureCode(),
        retryAt);
  }
}
