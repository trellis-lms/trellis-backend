package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.CardState;
import io.trellis.learningcontent.domain.review.model.Rating;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

/** One answer of a card, as its history shows it; an undone answer stays, marked. */
public record ReviewHistoryView(
    @NotNull Rating rating,
    @NotNull CardState stateBefore,
    @NotNull Instant reviewedAt,
    @NotNull LocalDate studyDate,
    @NotNull int scheduledDays,
    @NotNull Instant dueAfter,
    @NotNull int durationMs,
    @NotNull boolean undone) {}
