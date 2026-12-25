package io.trellis.learningcontent.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One running video lesson on the teacher's home; the figures are over every assignment of it.
 *
 * @param dueAt the due date of the running assignment due first
 * @param overdue students past a due date who have not finished
 */
public record HomeLesson(
    @NotNull String lessonId,
    @NotNull String title,
    @NotNull List<String> classNames,
    @NotNull Instant dueAt,
    int completed,
    int students,
    int overdue) {}
