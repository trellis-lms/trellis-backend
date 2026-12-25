package io.trellis.assessment.api.live;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/** The {@code type} of a message the server sends, as written on the wire. */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum LiveServerMessageType {
  ROOM_SNAPSHOT("room.snapshot"),
  LOBBY_CHANGED("lobby.changed"),
  QUESTION_PREPARE("question.prepare"),
  QUESTION_OPEN("question.open"),
  QUESTION_CLOSING("question.closing"),
  QUESTION_CLOSED("question.closed"),
  ANSWER_ACCEPTED("answer.accepted"),
  ANSWER_REFUSED("answer.refused"),
  QUESTION_PROGRESS("question.progress"),
  ROOM_PAUSED("room.paused"),
  ROOM_FINISHED("room.finished"),
  PONG("pong"),
  REMOVED("removed"),
  ERROR("error");

  private final String wire;
}
