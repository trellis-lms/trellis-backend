package io.trellis.learningcontent.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * A card at the head of today's queue.
 *
 * @param cardType {@code WORD} or {@code SENTENCE}
 * @param text the word, or the sentence
 */
public record HomeDueCard(
    @NotNull String id,
    @Schema(allowableValues = {"WORD", "SENTENCE"}) @NotNull String cardType,
    @NotNull String text) {}
