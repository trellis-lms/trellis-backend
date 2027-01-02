package io.trellis.assessment.application.reviewgame.view;

import io.trellis.assessment.api.dto.MistakeKind;
import jakarta.validation.constraints.NotNull;

/**
 * One released question, in the order of the paper.
 *
 * @param correct the caller got it right on that paper
 */
public record ReviewGameQuestionView(
    @NotNull String id,
    @NotNull int number,
    @NotNull MistakeKind kind,
    @NotNull boolean correct,
    @NotNull ReviewGameAskedView question) {}
