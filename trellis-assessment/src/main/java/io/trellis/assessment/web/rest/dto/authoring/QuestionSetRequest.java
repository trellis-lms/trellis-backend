package io.trellis.assessment.web.rest.dto.authoring;

import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.questionset.model.ExamItem;
import io.trellis.assessment.domain.questionset.model.ExamSection;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * A whole exam.
 *
 * @param bankId the bank it is filed in; absent means the default bank on create and "stay" on save
 */
public record QuestionSetRequest(
    String bankId,
    @NotNull String title,
    String description,
    String subject,
    String essayRubricLabel,
    @NotNull List<@NotNull @Valid Section> sections) {

  public record Section(String title, @NotNull List<@NotNull @Valid Item> items) {}

  /** {@code question.bankId} is ignored here: a new question goes to the exam's bank. */
  public record Item(
      String questionRevisionId, @NotNull BigDecimal points, @Valid QuestionRequest question) {}

  public ExamContent toContent() {
    return new ExamContent(
        title,
        description,
        subject,
        essayRubricLabel,
        sections.stream()
            .map(
                section ->
                    new ExamSection(
                        section.title(),
                        section.items().stream()
                            .map(
                                item ->
                                    new ExamItem(
                                        item.questionRevisionId(),
                                        item.points(),
                                        item.question() == null ? null : item.question().toBody()))
                            .toList()))
            .toList());
  }
}
