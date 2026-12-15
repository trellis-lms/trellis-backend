package io.trellis.platform.events.error;

/** Exception and precondition messages for event infrastructure in trellis-platform. */
public final class EventsMessages {
  private EventsMessages() {}

  public static final String DEAD_LETTER_WRITE_FAILED = "Dead-letter write to %s failed: %s";

  public static final String EVENT_VERSION_BELOW_ONE = "eventVersion starts at 1";
  public static final String EVENT_VERSION_TOO_NEW =
      "Event version %s is newer than %s understands (%s)";

  public static final String OUTBOX_VALUE_NOT_SERIALISABLE = "Outbox value is not serialisable: %s";

  public static final String READ_MODEL_UNKNOWN = "No read model named %s";

  public static final String REPLAY_SEND_FAILED = "Replay send failed: %s";

  public static final String RETRY_BACKOFF_INTERRUPTED = "Interrupted during event retry backoff";

  public static final String SMALLINT_OUT_OF_RANGE = "Value exceeds PostgreSQL smallint range";

  public static final class Fields {
    public static final String PAYLOAD = "payload";

    private Fields() {}
  }
}
