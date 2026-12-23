package io.trellis.assessment.web.rest.dto.authoring;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionContent;
import jakarta.validation.constraints.NotNull;

/**
 * One question as its author writes it.
 *
 * @param bankId the bank to file it in; absent means the default bank on create and "stay" on
 *     update
 */
public record QuestionRequest(
    String bankId,
    @NotNull QuestionType type,
    @NotNull String prompt,
    QuestionContent content,
    AnswerKey answerKey,
    String explanation,
    String subject,
    String topic,
    QuestionDifficulty difficulty,
    String language) {
  public QuestionBody toBody() {
    return new QuestionBody(
        type, prompt, content, answerKey, explanation, subject, topic, difficulty, language);
  }
}
