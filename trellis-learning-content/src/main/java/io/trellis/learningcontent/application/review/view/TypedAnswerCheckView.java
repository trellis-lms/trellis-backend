package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.answer.model.TypedAnswerResult;
import jakarta.validation.constraints.NotNull;

/**
 * @param result {@code RIGHT}, {@code NEAR} (right but for accents) or {@code WRONG}
 */
public record TypedAnswerCheckView(@NotNull TypedAnswerResult result) {}
