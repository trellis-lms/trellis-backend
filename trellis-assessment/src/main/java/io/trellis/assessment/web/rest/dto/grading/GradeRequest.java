package io.trellis.assessment.web.rest.dto.grading;

import io.trellis.assessment.domain.grading.model.ScoreChange;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * @param gradeNumber the grade the teacher read
 * @param items the questions to change; the others keep their points
 */
public record GradeRequest(
    Integer gradeNumber, @NotNull @Size(max = 500) List<Item> items, String reason) {
  public record Item(String questionRevisionId, BigDecimal points, String feedback) {}

  /** A null entry stays in place, to be reported as an unknown one. */
  public List<ScoreChange> changes() {
    return items.stream()
        .map(
            item ->
                item == null
                    ? null
                    : new ScoreChange(item.questionRevisionId(), item.points(), item.feedback()))
        .toList();
  }
}
