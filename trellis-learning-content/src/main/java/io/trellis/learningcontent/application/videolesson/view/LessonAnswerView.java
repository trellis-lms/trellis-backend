package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.application.video.view.PracticeGradingView;
import jakarta.validation.constraints.NotNull;

/**
 * @param sentenceCardCreated this answer put the sentence into the student's review
 * @param grading how the server graded the answer; null when this answer id was already stored
 */
public record LessonAnswerView(
    @NotNull MyLessonProgressView progress,
    @NotNull boolean sentenceCardCreated,
    PracticeGradingView grading) {}
