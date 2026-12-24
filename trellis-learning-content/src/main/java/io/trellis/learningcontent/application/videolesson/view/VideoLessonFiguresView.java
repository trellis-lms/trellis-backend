package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

/**
 * Over every assignment of the lesson.
 *
 * @param completionRate whole percent, or null when nobody is assigned
 */
public record VideoLessonFiguresView(
    @NotNull int assignments,
    @NotNull int students,
    @NotNull int completed,
    Integer completionRate) {}
