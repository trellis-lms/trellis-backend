package io.trellis.learningcontent.application.review.usecase.settings;

/**
 * The learner's sentence card settings.
 *
 * @param sentenceCardsAutomatic whether a missed practice sentence becomes a card by itself
 * @param sentenceCardsPerDay new sentence cards a day, 0 to 20, inside the fixed 10 new cards
 */
public record UpdateReviewSettingsCommand(
    Boolean sentenceCardsAutomatic, Integer sentenceCardsPerDay) {}
