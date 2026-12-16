package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;

/**
 * An item with its answer key and explanation, for the owner who authors it. The item stays the
 * learner-safe {@link ItemView}; the key and the explanation sit beside it, never inside it.
 */
public record ItemWithAnswerKeyView(
    @NotNull ItemView item, @NotNull AnswerKeyView answerKey, String explanation) {}
