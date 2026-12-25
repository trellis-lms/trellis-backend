package io.trellis.assessment.domain.livechallenge.policy;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.domain.livechallenge.model.LiveMove;
import io.trellis.assessment.domain.livechallenge.model.LiveStep;

/**
 * Which step a move leads to. A move carries the phase and position it was pressed in, so pressing
 * twice cannot skip a question.
 */
public final class LiveStateMachine {
  private LiveStateMachine() {}

  public static LiveStep step(
      final LiveChallengePhase phase,
      final int position,
      final int questionCount,
      final LiveMove move,
      final LiveChallengePhase seenPhase,
      final int seenPosition) {
    if (phase.over() || phase != seenPhase || position != seenPosition) {
      return LiveStep.NONE;
    }
    return switch (move) {
      case START -> phase == LiveChallengePhase.LOBBY ? LiveStep.PREPARE_NEXT : LiveStep.NONE;
      case NEXT -> {
        if (phase != LiveChallengePhase.REVEAL) {
          yield LiveStep.NONE;
        }
        yield position < questionCount ? LiveStep.PREPARE_NEXT : LiveStep.FINISH;
      }
      case CLOSE_QUESTION ->
          phase == LiveChallengePhase.OPEN ? LiveStep.CLOSE_QUESTION : LiveStep.NONE;
      case PAUSE -> phase == LiveChallengePhase.LOBBY ? LiveStep.NONE : LiveStep.PAUSE;
      case RESUME -> phase == LiveChallengePhase.LOBBY ? LiveStep.NONE : LiveStep.RESUME;
      case FINISH ->
          switch (phase) {
            case LOBBY -> LiveStep.CANCEL;
            case OPEN, CLOSING -> LiveStep.CLOSE_AND_FINISH;
            default -> LiveStep.FINISH;
          };
    };
  }
}
