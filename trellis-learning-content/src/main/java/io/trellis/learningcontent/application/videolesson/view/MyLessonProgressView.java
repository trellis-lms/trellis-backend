package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * @param completedAt when the last assigned step was done, or null
 * @param finishedAt when the lesson counted as finished, or null
 * @param late finished after the due date
 * @param quiz null when the lesson has no exam
 */
public record MyLessonProgressView(
    @NotNull List<SentenceProgressView> sentences,
    @NotNull List<String> savedWordIds,
    Instant completedAt,
    Instant finishedAt,
    @NotNull boolean late,
    MyQuizView quiz) {}
