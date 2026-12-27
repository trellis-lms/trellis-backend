package io.trellis.assessment.application.reviewgame.mapper;

import io.trellis.assessment.application.mistake.view.MistakeOriginView;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.view.ReviewGameView;

public final class ReviewGameMapper {
  private ReviewGameMapper() {}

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
