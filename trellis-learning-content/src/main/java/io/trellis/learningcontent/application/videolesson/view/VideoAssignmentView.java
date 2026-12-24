package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * @param quiz the exam that ends the lesson, or null
 * @param title of the revision the assignment pins
 * @param students assigned students now; former members are not counted
 * @param completionRate whole percent, or null when nobody is assigned
 */
public record VideoAssignmentView(
    @NotNull String id,
    @NotNull String lessonId,
    @NotNull String title,
    @NotNull List<AssignmentClassView> classes,
    @NotNull Instant opensAt,
    @NotNull Instant dueAt,
    @NotNull List<LessonStep> steps,
    QuizView quiz,
    @NotNull int students,
    @NotNull int completed,
    @NotNull int overdue,
    Integer completionRate) {}
