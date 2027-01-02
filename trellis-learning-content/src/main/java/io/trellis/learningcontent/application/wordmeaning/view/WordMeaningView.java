package io.trellis.learningcontent.application.wordmeaning.view;

import io.swagger.v3.oas.annotations.media.Schema;
import io.trellis.learningcontent.api.dto.WordClass;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * A word as it is used in one line.
 *
 * @param pronunciation for reading on screen; empty when unknown
 * @param reading the kana of a Japanese word, else empty
 * @param cardPronunciation what a card of this word is saved with
 */
public record WordMeaningView(
    @NotNull String meaning,
    @NotNull @Schema(requiredMode = Schema.RequiredMode.REQUIRED) WordClass wordClass,
    @NotNull String explanation,
    @NotNull String pronunciation,
    @NotNull String reading,
    @NotNull List<String> cardPronunciation) {}
