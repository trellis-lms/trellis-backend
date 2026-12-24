package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.ReadingStyle;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Lesson content as the editor holds it. Bean Validation checks shape only; {@code
 * LessonContentRules} owns the limits. A part that is not written yet is left out.
 */
public record LessonContentRequest(
    @NotNull String videoId,
    String title,
    String channelName,
    Integer durationSeconds,
    @NotNull String language,
    String transcriptId,
    List<@NotNull @Valid LessonCueRequest> cues,
    List<@NotNull Integer> keyCueIndexes,
    List<@NotNull @Valid LessonWordRequest> words,
    String convertedFrom,
    ReadingStyle readingStyle) {
  public LessonContent toContent() {
    return new LessonContent(
        videoId,
        title,
        channelName,
        durationSeconds == null ? 0 : durationSeconds,
        language,
        transcriptId,
        cues == null ? List.of() : cues.stream().map(LessonCueRequest::toCue).toList(),
        keyCueIndexes,
        words == null ? List.of() : words.stream().map(LessonWordRequest::toWord).toList(),
        convertedFrom,
        readingStyle);
  }
}
