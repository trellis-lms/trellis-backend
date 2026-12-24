package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The learner's cards by bucket, as the home's stacked bar: young and mature split at an interval
 * of 21 days; a suspended card counts only as suspended.
 *
 * @param forgetful cards forgotten often (three lapses or more), whatever their state
 * @param languages the languages the learner has cards in, for the filter
 */
public record ReviewCardTotalsView(
    @NotNull int newCards,
    @NotNull int learning,
    @NotNull int young,
    @NotNull int mature,
    @NotNull int suspended,
    @NotNull int forgetful,
    @NotNull int total,
    @NotNull List<String> languages) {}
