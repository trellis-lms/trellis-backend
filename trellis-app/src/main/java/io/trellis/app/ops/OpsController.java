package io.trellis.app.ops;

import io.trellis.app.ops.application.OpsGate;
import io.trellis.app.ops.mapper.OpsMapper;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.events.application.EventOperations;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recovery endpoints for operators: replay a DLQ, rebuild a read model. Gated by the {@code opsApi}
 * flag.
 */
@RestController
@RequestMapping("/api/ops")
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class OpsController {
  private static final String DEFAULT_REPLAY_MAX = "100";

  private final OpsGate gate;
  private final EventOperations operations;

  @PostMapping("/events/{eventType}/dlq/replay")
  ReplayResponse replay(
      final RequestContext ctx,
      @PathVariable final String eventType,
      @RequestParam(defaultValue = DEFAULT_REPLAY_MAX) final int max) {
    gate.check();
    return OpsMapper.toReplayResponse(eventType, operations.replayDeadLetters(ctx, eventType, max));
  }

  @GetMapping("/read-models")
  List<String> readModels(final RequestContext ctx) {
    gate.check();
    return operations.readModelNames(ctx);
  }

  @PostMapping("/read-models/{name}/rebuild")
  RebuildResponse rebuild(final RequestContext ctx, @PathVariable final String name) {
    gate.check();
    return OpsMapper.toRebuildResponse(name, operations.rebuildReadModel(ctx, name));
  }

  public record ReplayResponse(String eventType, int replayed) {}

  public record RebuildResponse(String readModel, long processed) {}
}
