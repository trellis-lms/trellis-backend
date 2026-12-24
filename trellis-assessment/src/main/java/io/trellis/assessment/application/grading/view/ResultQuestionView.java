package io.trellis.assessment.application.grading.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.QuestionContent;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * One question of a released paper.
 *
 * @param points what it earned
 * @param feedback the teacher's comment, open with the score
 * @param response what the student answered, with every part null when they did not
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResultQuestionView(
    @NotNull String questionRevisionId,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull QuestionContent content,
    @NotNull BigDecimal maxPoints,
    BigDecimal points,
    String feedback,
    AnswerResponse response,
    AnswerKey answerKey,
    String explanation) {}
