package io.trellis.assessment.application.question.view;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.QuestionContent;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** The owner's view of a question at one revision, answer key included. */
public record QuestionView(
    @NotNull String id,
    @NotNull String bankId,
    @NotNull String revisionId,
    int revision,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull QuestionContent content,
    @NotNull AnswerKey answerKey,
    String explanation,
    String subject,
    String topic,
    QuestionDifficulty difficulty,
    String language,
    @NotNull Instant updatedAt) {}
