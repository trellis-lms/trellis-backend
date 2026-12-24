package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Cards coming due on one study day; today's count includes the overdue ones. */
public record ForecastDayView(@NotNull LocalDate day, @NotNull int count) {}
