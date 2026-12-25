package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;

/**
 * Whether the sorted topic was written; false when the learner has chosen one, which is kept, or
 * the card is not a word.
 */
public record WordTopicResultView(@NotNull boolean applied) {}
