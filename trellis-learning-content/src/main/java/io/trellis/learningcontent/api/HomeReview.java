package io.trellis.learningcontent.api;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param due cards in today's review queue
 * @param learned cards that passed their learning steps and are being reviewed
 * @param next the head of the queue
 */
public record HomeReview(long due, long learned, @NotNull List<HomeDueCard> next) {}
