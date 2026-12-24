package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One card with its sentences and its answers, oldest first; the card's version is the ETag. */
public record ReviewCardDetailView(
    @NotNull ReviewCardView card, @NotNull List<ReviewHistoryView> history) {}
