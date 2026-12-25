package io.trellis.assessment.api.live;

import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/** The {@code type} of a message a client sends, as written on the wire. */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum LiveClientMessageType {
  ANSWER("answer"),
  PING("ping"),
  HOST_START("host.start"),
  HOST_NEXT("host.next"),
  HOST_CLOSE_QUESTION("host.close_question"),
  HOST_PAUSE("host.pause"),
  HOST_RESUME("host.resume"),
  HOST_FINISH("host.finish"),
  HOST_REMOVE_PLAYER("host.remove_player");

  private final String wire;

  public static Optional<LiveClientMessageType> ofWire(final String wire) {
    return Arrays.stream(values()).filter(type -> type.wire.equals(wire)).findFirst();
  }
}
