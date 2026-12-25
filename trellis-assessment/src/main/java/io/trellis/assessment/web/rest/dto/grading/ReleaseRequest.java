package io.trellis.assessment.web.rest.dto.grading;

import io.trellis.assessment.application.grading.support.ReleaseChoices;
import io.trellis.assessment.domain.grading.model.ReleaseChoice;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ReleaseRequest(@NotEmpty @Size(max = ReleaseChoices.MAX_PAPERS) List<Paper> papers) {
  public record Paper(String studentId, String guestId, String attemptId, Integer gradeNumber) {}

  /** A null entry stays in place, to be reported as a missing one. */
  public List<ReleaseChoice> choices() {
    return papers.stream()
        .map(
            paper ->
                paper == null
                    ? null
                    : new ReleaseChoice(
                        paper.studentId(), paper.guestId(), paper.attemptId(), paper.gradeNumber()))
        .toList();
  }
}
