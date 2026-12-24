package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.view.ReviewCardView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of cards; {@code nextCursor} is null exactly when {@code hasNext} is false. */
public record ReviewCardPage(
    @NotNull List<ReviewCardView> items, String nextCursor, @NotNull boolean hasNext) {}
