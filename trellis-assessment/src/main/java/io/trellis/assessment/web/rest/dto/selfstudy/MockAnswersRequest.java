package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** The whole of the answers: a question left out is unanswered. */
public record MockAnswersRequest(@NotNull List<@NotNull @Valid MockAnswerRequest> answers) {

  public record MockAnswerRequest(
      @NotNull String questionId,
      List<@NotNull String> choiceIds,
      List<@NotNull @Valid MockStatementRequest> statements,
      String text) {}

  public record MockStatementRequest(@NotNull String choiceId, @NotNull Boolean value) {}

  public List<MockAnswer> toAnswers() {
    return answers.stream()
        .map(
            answer ->
                new MockAnswer(
                    answer.questionId(),
                    answer.choiceIds(),
                    answer.statements() == null
                        ? null
                        : answer.statements().stream()
                            .map(
                                statement ->
                                    new MockAnswer.Statement(
                                        statement.choiceId(), statement.value()))
                            .toList(),
                    answer.text()))
        .toList();
  }
}
