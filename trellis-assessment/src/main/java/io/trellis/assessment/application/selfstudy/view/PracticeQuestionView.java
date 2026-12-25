package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;

public record PracticeQuestionView(@NotNull String id, @NotNull String content) {}
