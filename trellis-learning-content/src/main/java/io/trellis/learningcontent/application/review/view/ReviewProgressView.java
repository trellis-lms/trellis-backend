package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;

/**
 * The review home's figures about the learner's habit.
 *
 * @param streak study days in a row, up to today or yesterday
 * @param studiedToday whether today's study day already counts
 * @param retention share of review cards answered good or easy over 30 study days, 0 to 1; null
 *     without any such answer
 * @param minutesToday what today's queue is expected to take, 0 when it is empty
 */
public record ReviewProgressView(
    @NotNull int streak,
    @NotNull boolean studiedToday,
    Double retention,
    @NotNull int minutesToday) {}
