package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.application.livechallenge.port.LiveLink;
import io.trellis.assessment.domain.livechallenge.model.LiveMove;
import java.time.Instant;
import java.util.List;

/** Everything that changes a room goes through its queue as one of these. */
public sealed interface RoomCommand {
  record Join(LiveLink link) implements RoomCommand {}

  record Leave(LiveLink link, Instant at) implements RoomCommand {}

  /**
   * @param arrivedAt stamped when the frame arrived, before queuing; it decides lateness and speed
   */
  record Answer(LiveLink link, Integer position, List<String> choices, Instant arrivedAt)
      implements RoomCommand {}

  /**
   * @param seenPhase what the teacher's page showed; a command for another moment does nothing
   */
  record Host(LiveLink link, LiveMove move, LiveChallengePhase seenPhase, Integer seenPosition)
      implements RoomCommand {}

  record RemovePlayer(LiveLink link, Long studentId) implements RoomCommand {}

  /** A deadline of one question passed; for an earlier question it does nothing. */
  record Due(Deadline deadline, int position) implements RoomCommand {}

  record Expire() implements RoomCommand {}

  record Stop() implements RoomCommand {}

  enum Deadline {
    OPEN,
    TIME_UP,
    CLOSE,
    ADVANCE
  }
}
