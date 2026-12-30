package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.dto.TranscriptFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * A transcript as the REST API returns it. {@code @NotNull} marks the fields that are always
 * present: the OpenAPI document (and the clients generated from it) declares them required.
 *
 * @param id decimal string
 * @param failureCode only when {@code status} is {@code FAILED}
 * @param video null until the worker has reported it
 * @param track null until the transcript is ready
 * @param segments empty until the transcript is ready
 * @param translation empty unless a target language was requested and the transcript is ready
 * @param completedAt null while pending
 * @param availableTranslations target languages of stored machine translations, sorted
 * @param availableLanguages the languages the video has captions in, only on {@code
 *     LANGUAGE_UNAVAILABLE}
 * @param fallbackTranscriptId decimal string: the ready transcript of the video's own captions,
 *     only on {@code LANGUAGE_UNAVAILABLE}
 */
public record TranscriptView(
    @NotNull String id,
    @NotNull TranscriptStatus status,
    TranscriptFailureCode failureCode,
    @NotNull String videoId,
    @NotNull String language,
    String translateTo,
    VideoInfo video,
    Track track,
    @NotNull List<Segment> segments,
    @NotNull List<Segment> translation,
    @NotNull Instant requestedAt,
    Instant completedAt,
    @NotNull List<String> availableTranslations,
    @NotNull List<String> availableLanguages,
    String fallbackTranscriptId) {

  public record VideoInfo(String title, String channelName) {}

  public record Track(
      @NotNull CaptionTrackKind kind, @NotNull String sourceLanguage, @NotNull boolean kindKnown) {}

  public record Segment(@NotNull long startMs, @NotNull long endMs, @NotNull String text) {}
}
