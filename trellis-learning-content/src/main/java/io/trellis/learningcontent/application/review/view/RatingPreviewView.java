package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.Rating;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** When the card would come back after one rating, computed now on the server. */
public record RatingPreviewView(
    @NotNull Rating rating, @NotNull Instant dueAt, @NotNull int scheduledDays) {}
