package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.view.ReviewDayAnswerView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of a day's answers; {@code nextCursor} is null exactly when nothing follows. */
public record ReviewDayAnswerPage(
    @NotNull List<ReviewDayAnswerView> items, String nextCursor, @NotNull boolean hasNext) {}
