package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * The next cards to answer and what is left of the day.
 *
 * @param batch at most 20 cards, in order, each with its previews
 * @param counts the whole day queue by kind, so the home and the session agree
 * @param left what today's limits still allow
 * @param studyDay the learner's study day, which starts at 04:00 local time
 */
public record ReviewQueueView(
    @NotNull List<ReviewCardView> batch,
    @NotNull QueueCountsView counts,
    @NotNull QueueLeftView left,
    @NotNull LocalDate studyDay) {

  /** Cards in today's queue: {@code newCards} not answered before, then learning and review. */
  public record QueueCountsView(
      @NotNull int newCards, @NotNull int learning, @NotNull int reviews) {}

  /** What today's limits still allow. */
  public record QueueLeftView(
      @NotNull int newCards, @NotNull int sentences, @NotNull int reviews) {}
}
