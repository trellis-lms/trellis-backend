package io.trellis.assessment.application.question.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param usedInExam whether any saved exam revision holds this question
 */
public record QuestionListItemView(@NotNull QuestionView question, boolean usedInExam) {}
