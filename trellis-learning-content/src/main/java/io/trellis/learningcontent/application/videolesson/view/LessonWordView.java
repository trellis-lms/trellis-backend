package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

public record LessonWordView(
    @NotNull String id, @NotNull String word, @NotNull String meaning, @NotNull int cueIndex) {}
