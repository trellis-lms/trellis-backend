package io.trellis.assessment.api.live;

/** Fixed words of the live connection. */
public final class LiveProtocol {
  /** The only subprotocol the server answers with; the ticket is the other one a client offers. */
  public static final String SUBPROTOCOL = "trellis.live.v1";

  public static final String PATH = "/ws/live-challenges/";

  /** Close codes of the server, beside the standard ones (1000, 1008, 1012). */
  /** The connection broke a rule of the protocol. */
  public static final int CLOSE_POLICY = 1008;

  /** The server stops or gave the room up: reconnect. */
  public static final int CLOSE_RESTART = 1012;

  public static final int CLOSE_REPLACED = 4001;

  public static final int CLOSE_REMOVED = 4002;

  /** No sign of life, or the connection could not keep up: reconnect. */
  public static final int CLOSE_LOST = 4003;

  public static final int CLOSE_ROOM_OVER = 4004;

  private LiveProtocol() {}
}
