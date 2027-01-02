package io.trellis.assessment.application.reviewgame.mapper;

import io.trellis.assessment.application.mistake.view.MistakeOriginView;
import io.trellis.assessment.application.mistake.view.MistakeQuestionView;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.view.ReviewGameAskedView;
import io.trellis.assessment.application.reviewgame.view.ReviewGameOptionView;
import io.trellis.assessment.application.reviewgame.view.ReviewGameView;

public final class ReviewGameMapper {
  private ReviewGameMapper() {}

  /** Drops every key the question carries. */
  public static ReviewGameAskedView toAskedView(final MistakeQuestionView question) {
    return new ReviewGameAskedView(
        question.prompt(),
        question.options().stream()
            .map(option -> new ReviewGameOptionView(option.id(), option.text()))
            .toList(),
        question.explanation());
  }

  /**
   * @param place the round as the notebook names it: its title, and the class as its note
   */
  public static ReviewGameView toView(
      final ReviewGameQueries.DeckRow deck, final MistakeOriginView place) {
    return new ReviewGameView(
        deck.roundId().toString(),
        place.title(),
        place.note(),
        place.formerClass(),
        deck.questions(),
        deck.missed(),
        deck.raceable(),
        deck.partial(),
        deck.bestScore());
  }
}
