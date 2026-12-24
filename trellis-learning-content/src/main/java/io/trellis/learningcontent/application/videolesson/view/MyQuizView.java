package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.QuizState;
import jakarta.validation.constraints.NotNull;

/** The exam that ends the lesson, and where the student stands with it. */
public record MyQuizView(@NotNull String roundId, @NotNull String name, @NotNull QuizState state) {}
