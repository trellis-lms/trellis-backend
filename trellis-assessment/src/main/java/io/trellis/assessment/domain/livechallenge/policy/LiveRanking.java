package io.trellis.assessment.domain.livechallenge.policy;

import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Places the players who are still in the room by points. Equal points share a place (1, 1, 3);
 * time never decides, or it would order them although speed points are off.
 */
public final class LiveRanking {
  private static final Comparator<LiveParticipant> BETTER_FIRST =
      Comparator.comparingInt(LiveParticipant::points).reversed();

  private LiveRanking() {}

  public record Place(LiveParticipant participant, int rank) {}

  public static List<Place> rank(final Collection<LiveParticipant> participants) {
    final List<LiveParticipant> ordered =
        participants.stream()
            .filter(participant -> !participant.removed())
            .sorted(BETTER_FIRST.thenComparing(LiveParticipant::studentId))
            .toList();
    final List<Place> places = new ArrayList<>(ordered.size());
    for (int i = 0; i < ordered.size(); i++) {
      final boolean tied = i > 0 && BETTER_FIRST.compare(ordered.get(i - 1), ordered.get(i)) == 0;
      places.add(new Place(ordered.get(i), tied ? places.get(i - 1).rank() : i + 1));
    }
    return places;
  }
}
