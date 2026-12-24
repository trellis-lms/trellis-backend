package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.question.model.QuestionContent;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** One question of a paper a student is taking: what it asks, without any part of its answer. */
public record AttemptQuestionView(
    @NotNull String questionRevisionId,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull QuestionContent content,
    @NotNull BigDecimal points) {}
