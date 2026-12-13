package io.trellis.app.dev.mapper;

import io.trellis.app.dev.DevOutboxController;
import java.util.UUID;

public final class DevOutboxMapper {
  private DevOutboxMapper() {}

  public static DevOutboxController.PingResponse toPingResponse(final UUID eventId) {
    return new DevOutboxController.PingResponse(eventId);
  }

  public static DevOutboxController.ReceivedResponse toReceivedResponse(
      final long received, final UUID lastEventId) {
    return new DevOutboxController.ReceivedResponse(received, lastEventId);
  }
}
