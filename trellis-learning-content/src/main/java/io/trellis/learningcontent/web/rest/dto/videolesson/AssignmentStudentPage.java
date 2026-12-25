package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.application.videolesson.view.RosterStudentView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AssignmentStudentPage(
    @NotNull List<RosterStudentView> items, String nextCursor, boolean hasNext) {}
