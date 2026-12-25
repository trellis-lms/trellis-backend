package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;

/**
 * The learner's review settings; {@code version} is the ETag. {@code newPerDay} and {@code
 * reviewsPerDay} are fixed and only shown.
 */
public record ReviewSettingsView(
    @NotNull boolean sentenceCardsAutomatic,
    @NotNull int sentenceCardsPerDay,
    @NotNull int newPerDay,
    @NotNull int reviewsPerDay,
    @NotNull int dailyGoalMinutes,
    @NotNull long version) {}
