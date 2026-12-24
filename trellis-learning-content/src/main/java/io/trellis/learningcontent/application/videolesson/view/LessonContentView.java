package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.ReadingStyle;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LessonContentView(
    @NotNull String videoId,
    @NotNull String title,
    @NotNull String channelName,
    @NotNull int durationSeconds,
    @NotNull String language,
    String transcriptId,
    @NotNull List<LessonCueView> cues,
    @NotNull List<Integer> keyCueIndexes,
    @NotNull List<LessonWordView> words,
    String convertedFrom,
    ReadingStyle readingStyle) {}
