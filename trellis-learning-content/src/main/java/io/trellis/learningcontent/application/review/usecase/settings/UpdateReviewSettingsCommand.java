package io.trellis.learningcontent.application.review.usecase.settings;

/**
 * The learner's study settings.
 *
 * @param sentenceCardsAutomatic whether a missed practice sentence becomes a card by itself
 * @param sentenceCardsPerDay new sentence cards a day, 0 to 20, inside the fixed 10 new cards
 * @param dailyGoalMinutes minutes a day the learner aims for, 5 to 240; null keeps the goal
 */
public record UpdateReviewSettingsCommand(
    Boolean sentenceCardsAutomatic, Integer sentenceCardsPerDay, Integer dailyGoalMinutes) {}
