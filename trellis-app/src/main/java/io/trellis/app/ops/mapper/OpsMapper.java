package io.trellis.app.ops.mapper;

import io.trellis.app.ops.OpsController;

public final class OpsMapper {
  private OpsMapper() {}

  public static OpsController.ReplayResponse toReplayResponse(
      final String eventType, final int replayed) {
    return new OpsController.ReplayResponse(eventType, replayed);
  }

  public static OpsController.RebuildResponse toRebuildResponse(
      final String readModel, final long processed) {
    return new OpsController.RebuildResponse(readModel, processed);
  }
}
