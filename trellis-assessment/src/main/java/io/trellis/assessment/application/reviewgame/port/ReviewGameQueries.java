package io.trellis.assessment.application.reviewgame.port;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * The released questions a student may play at a moment, read through the notebook's own rule of
 * what is open.
 */
public interface ReviewGameQueries {
  /** Newest round first; a round without a playable question is not listed. */
  List<DeckRow> page(MistakeQueries.Scope scope, String search, long offset, int limit);

  long count(MistakeQueries.Scope scope, String search);

  Optional<DeckRow> deck(MistakeQueries.Scope scope, Long roundId);

  /** The questions of one paper whose key is open. */
  List<PlayableRow> playable(MistakeQueries.Scope scope, Long attemptId);

  /**
   * One round, played from the newest hand-in that has something to play.
   *
   * @param raceable the questions the timed game asks: all but those with several answers
   * @param partial only the questions answered right show their key
   * @param bestScore null while the game was never finished
   */
  record DeckRow(
      Long roundId,
      Long attemptId,
      int questions,
      int missed,
      int raceable,
      boolean partial,
      Integer bestScore) {}

  record PlayableRow(
      Long questionRevisionId, MistakeKind kind, boolean correct, Instant explanationsFrom) {}
}
