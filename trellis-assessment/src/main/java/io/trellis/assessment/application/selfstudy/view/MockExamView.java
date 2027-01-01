package io.trellis.assessment.application.selfstudy.view;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One mock exam. While it is open the questions carry no key, answer or explanation.
 *
 * @param remainingSeconds by the server's clock; null when untimed or handed in
 * @param score out of ten; null while open, or when nothing can be marked
 */
public record MockExamView(
    @NotNull String id,
    @NotNull String practiceSetId,
    @NotNull Instant startedAt,
    Instant deadlineAt,
    Instant submittedAt,
    Long remainingSeconds,
    Integer timeLimitMinutes,
    BigDecimal score,
    Integer rightCount,
    Integer markedCount,
    @NotNull List<MockQuestionView> questions,
    @NotNull List<MockAnswerView> answers) {

  /**
   * @param mark null while the exam is open
   */
  public record MockQuestionView(
      @NotNull String id,
      @NotNull MistakeKind kind,
      @NotNull String prompt,
      @NotNull List<MockChoiceView> choices,
      String answer,
      String explanation,
      MockMark mark) {}

  /** {@code correct} is null while the exam is open. */
  public record MockChoiceView(@NotNull String id, @NotNull String text, Boolean correct) {}

  public record MockAnswerView(
      @NotNull String questionId,
      @NotNull List<String> choiceIds,
      @NotNull List<MockStatementView> statements,
      @NotNull String text) {}

  public record MockStatementView(@NotNull String choiceId, @NotNull boolean value) {}
}
