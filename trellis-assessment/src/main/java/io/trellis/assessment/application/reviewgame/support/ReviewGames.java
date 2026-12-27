package io.trellis.assessment.application.reviewgame.support;

import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.support.MistakeViews;
import io.trellis.assessment.application.mistake.view.MistakeOriginView;
import io.trellis.assessment.application.reviewgame.mapper.ReviewGameMapper;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.view.ReviewGameView;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Names decks the way the notebook names the places a question was missed. */
@Component
@RequiredArgsConstructor
public class ReviewGames {
  private final MistakeViews mistakeViews;

  public List<ReviewGameView> of(
      final MistakeQueries.Scope scope, final List<ReviewGameQueries.DeckRow> decks) {
    final List<MistakeOriginView> places =
        mistakeViews.originsOf(
            scope,
            decks.stream()
                .map(
                    deck ->
                        new MistakeQueries.OriginRow(
                            MistakeSource.EXAM, deck.roundId().toString(), null, null))
                .toList());

    final List<ReviewGameView> views = new ArrayList<>(decks.size());
    for (int index = 0; index < decks.size(); index++) {
      views.add(ReviewGameMapper.toView(decks.get(index), places.get(index)));
    }
    return views;
  }
}
