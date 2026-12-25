package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.domain.livechallenge.model.LiveMove;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import io.trellis.assessment.domain.livechallenge.model.LiveStep;
import io.trellis.assessment.domain.livechallenge.policy.LiveRanking;
import io.trellis.assessment.domain.livechallenge.policy.LiveScoring;
import io.trellis.assessment.domain.livechallenge.policy.LiveStateMachine;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The rules of a live room that need no room. */
class LiveScoringTest {
  @ParameterizedTest
  @CsvSource({
    "0, true, true, 1000",
    "1000, true, true, 975",
    "10000, true, true, 750",
    "20000, true, true, 500",
    "20300, true, true, 500",
    "20000, true, false, 1000",
    "0, false, true, 0"
  })
  void pointsFollowTheTimeTaken(
      final long time, final boolean correct, final boolean speed, final int points) {
    assertEquals(points, LiveScoring.points(correct, time, 20_000, speed));
  }

  @Test
  void equalPointsShareAPlace() {
    // Given
    val players = List.of(player(1, 900), player(2, 1000), player(3, 1000));

    // When
    val places = LiveRanking.rank(players);

    // Then
    assertEquals(List.of(1, 1, 3), places.stream().map(LiveRanking.Place::rank).toList());
  }

  @ParameterizedTest
  @CsvSource({
    "LOBBY, 0, START, LOBBY, 0, PREPARE_NEXT",
    "REVEAL, 1, NEXT, REVEAL, 1, PREPARE_NEXT",
    "REVEAL, 3, NEXT, REVEAL, 3, FINISH",
    "OPEN, 2, NEXT, REVEAL, 1, NONE",
    "OPEN, 2, CLOSE_QUESTION, OPEN, 2, CLOSE_QUESTION",
    "OPEN, 2, FINISH, OPEN, 2, CLOSE_AND_FINISH",
    "PREPARE, 2, FINISH, PREPARE, 2, FINISH",
    "LOBBY, 0, FINISH, LOBBY, 0, CANCEL",
    "FINISHED, 3, NEXT, FINISHED, 3, NONE"
  })
  void aCommandForAnotherMomentDoesNothing(
      final LiveChallengePhase phase,
      final int position,
      final LiveMove move,
      final LiveChallengePhase seenPhase,
      final int seenPosition,
      final LiveStep step) {
    assertEquals(step, LiveStateMachine.step(phase, position, 3, move, seenPhase, seenPosition));
  }

  private static LiveParticipant player(final long id, final int points) {
    return new LiveParticipant(id, points, 0, null, null);
  }
}
