package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param sentenceCardCreated this answer put the sentence into the student's review
 */
public record LessonAnswerView(
    @NotNull MyLessonProgressView progress, @NotNull boolean sentenceCardCreated) {}
