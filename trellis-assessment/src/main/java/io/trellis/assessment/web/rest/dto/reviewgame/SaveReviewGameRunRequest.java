package io.trellis.assessment.web.rest.dto.reviewgame;

import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameRunCommand;
import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One finished timed game; the server marks the answers in the order given and scores them. */
public record SaveReviewGameRunRequest(
    @NotNull String clientRunId, @NotNull List<@NotNull @Valid Answer> answers) {

  public record Answer(
      @NotNull String questionId,
      String statementId,
      List<@NotNull String> choiceIds,
      String typed) {}

  public SaveReviewGameRunCommand toCommand() {
    return new SaveReviewGameRunCommand(
        clientRunId,
        answers.stream()
            .map(
                answer ->
                    new ReviewGameReply(
                        answer.questionId(),
                        answer.statementId(),
                        answer.choiceIds(),
                        answer.typed()))
            .toList());
  }
}
