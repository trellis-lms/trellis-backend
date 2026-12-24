package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param content the revision the assignment pins
 * @param students assigned students in the order to chase them, then former members with work
 */
public record VideoAssignmentDetailView(
    @NotNull VideoAssignmentView summary,
    @NotNull LessonContentView content,
    @NotNull List<RosterStudentView> students) {}
