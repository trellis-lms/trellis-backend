package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param active lessons with a due date ahead
 * @param completionRate whole percent over every assignment, or null when nobody is assigned
 * @param overdue students past a due date who have not finished, over every assignment
 * @param languages every language the teacher has a lesson in, for the list's filter
 */
public record VideoLessonTotalsView(
    @NotNull int lessons,
    @NotNull int active,
    Integer completionRate,
    @NotNull int overdue,
    @NotNull List<String> languages) {}
