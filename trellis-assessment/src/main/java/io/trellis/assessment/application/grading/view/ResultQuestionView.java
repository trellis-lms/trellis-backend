package io.trellis.assessment.application.grading.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.QuestionMark;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.QuestionContent;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * One question of a released paper.
 *
 * @param mark right, partly, wrong or waiting; open with the marks or with the points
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
    QuestionMark mark,
    BigDecimal points,
    String feedback,
    AnswerResponse response,
    AnswerKey answerKey,
    String explanation) {}
