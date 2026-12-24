package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

/** The exam round that ends a lesson. */
public record QuizView(@NotNull String roundId, @NotNull String name) {}
