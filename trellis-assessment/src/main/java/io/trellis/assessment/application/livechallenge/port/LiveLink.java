package io.trellis.assessment.application.livechallenge.port;

import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.api.live.LiveServerMessageType;

/**
 * One connection as a room sees it. Neither method blocks: messages are queued and leave in order,
 * and a connection that cannot keep up is dropped by its own side.
 */
public interface LiveLink {
  Long personId();

  LiveRole role();

  /**
   * @param data the message's {@code data} as JSON; the link adds the envelope and its number
   */
  void send(LiveServerMessageType type, String data);

  /** Closes after what is already queued. */
  void close(int code);

  boolean isOpen();
}
