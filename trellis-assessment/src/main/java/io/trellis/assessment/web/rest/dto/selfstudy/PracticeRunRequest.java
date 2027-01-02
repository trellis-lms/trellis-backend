package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.api.dto.PracticeRunMode;
import io.trellis.assessment.application.selfstudy.validation.PracticeRunCommand;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One practice. The server marks {@code answers} in the order they were given; {@code mode} says
 * how it was practised, a quiz when absent.
 */
public record PracticeRunRequest(
    @NotNull String clientRunId,
    PracticeRunMode mode,
    List<@NotNull @Valid PracticeAnswerRequest> answers,
    Instant practisedAt) {

  /**
   * {@code choiceIds} are the 1-based positions of the chosen options; {@code isKnown} counts only
   * for a question without a key, and for every question of a flashcard run. A true/false group may
   * be answered one statement at a time, with {@code statementId}.
   */
  public record PracticeAnswerRequest(
      @NotNull String questionId,
      String statementId,
      List<@NotNull String> choiceIds,
      String typed,
      Boolean isKnown) {}

  public PracticeRunCommand toCommand() {
    return new PracticeRunCommand(
        clientRunId,
        mode,
        answers == null
            ? List.of()
            : answers.stream()
                .map(
                    answer ->
                        new PracticeReply(
                            answer.questionId(),
                            answer.statementId(),
                            answer.choiceIds(),
                            answer.typed(),
                            answer.isKnown()))
                .toList(),
        practisedAt);
  }
}
