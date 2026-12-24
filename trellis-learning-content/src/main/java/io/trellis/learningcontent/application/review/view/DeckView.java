package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.DeckKind;
import jakarta.validation.constraints.NotNull;

/**
 * One deck: the learner's own words, or the sentence cards of one video.
 *
 * @param id {@code own} or {@code video-<videoId>}, the queue's and the list's {@code deck}
 * @param title the video title; null for the own deck
 * @param due cards due before the next study day
 * @param fresh new cards not answered yet
 */
public record DeckView(
    @NotNull String id,
    @NotNull DeckKind kind,
    String title,
    @NotNull int due,
    @NotNull int fresh,
    @NotNull int total) {}
