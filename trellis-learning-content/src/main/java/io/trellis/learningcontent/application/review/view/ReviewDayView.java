package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * One study day of the calendar.
 *
 * @param answers cards answered that day, undone answers left out
 * @param minutes the time those answers took, to the nearest minute and at least 1; 0 without
 *     answers
 * @param due cards falling due, today's including the overdue ones; null on a past day
 */
public record ReviewDayView(
    @NotNull LocalDate day,
    @NotNull int answers,
    @NotNull DayRatingsView ratings,
    @NotNull int minutes,
    Integer due) {

  /** How many of the day's answers got each rating. */
  public record DayRatingsView(
      @NotNull int again, @NotNull int hard, @NotNull int good, @NotNull int easy) {}
}
