package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.domain.videolesson.value.AssignmentTerms;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record AssignVideoLessonRequest(
    @NotNull List<@NotNull String> classIds,
    @NotNull Instant opensAt,
    @NotNull Instant dueAt,
    @NotNull List<@NotNull LessonStep> steps) {

  public AssignmentTerms toTerms() {
    return new AssignmentTerms(classIds, opensAt, dueAt, steps);
  }
}
