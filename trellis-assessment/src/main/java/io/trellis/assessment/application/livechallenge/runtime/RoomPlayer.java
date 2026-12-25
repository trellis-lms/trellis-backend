package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.application.livechallenge.port.LiveLink;
import io.trellis.assessment.domain.livechallenge.model.LiveParticipant;
import java.time.Instant;

/** A seated player, as the room's thread keeps them. */
class RoomPlayer {
  final Long studentId;
  final String name;
  LiveParticipant standing;
  LiveLink link;
  Instant droppedAt;

  RoomPlayer(final LiveParticipant standing, final String name) {
    this.studentId = standing.studentId();
    this.name = name;
    this.standing = standing;
  }

  boolean removed() {
    return standing.removed();
  }
}
