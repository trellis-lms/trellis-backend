package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.application.selfstudy.validation.PracticeSetContent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * A set as the student saves it. {@code questions} are the questions of {@code text} in order, each
 * as a canonical string of what makes it that question; the server only compares them.
 */
public record PracticeSetRequest(
    @NotNull String title,
    String subject,
    @NotNull String text,
    @NotNull List<@NotNull @Valid PracticeQuestionRequest> questions) {

  /**
   * {@code kind} and {@code explanation} are what the mistakes notebook shows the question with.
   */
  public record PracticeQuestionRequest(
      @NotNull String content, MistakeKind kind, String explanation) {}

  public PracticeSetContent toContent() {
    return new PracticeSetContent(
        title,
        subject,
        text,
        questions.stream()
            .map(
                question ->
                    new PracticeSetContent.Question(
                        question.content(), question.kind(), question.explanation()))
            .toList());
  }
}
