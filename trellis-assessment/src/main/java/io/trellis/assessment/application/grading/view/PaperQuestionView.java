package io.trellis.assessment.application.grading.view;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.QuestionContent;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * One question of a paper with its key.
 *
 * @param points what it earned, or null while it waits
 * @param manual a person scores it, so its points and comment can be written
 * @param response what the student answered, with every part null when they did not
 */
public record PaperQuestionView(
    @NotNull String questionRevisionId,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull QuestionContent content,
    @NotNull BigDecimal maxPoints,
    BigDecimal points,
    String feedback,
    boolean manual,
    @NotNull AnswerResponse response,
    AnswerKey answerKey,
    String explanation) {}
