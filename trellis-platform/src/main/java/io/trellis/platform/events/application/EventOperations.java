package io.trellis.platform.events.application;

import io.trellis.common.aop.Audited;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.aop.LogExecution;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.events.error.EventsMessages;
import io.trellis.platform.events.replay.DeadLetterReplayer;
import io.trellis.platform.events.replay.ReadModelRebuilder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recovery operations, guarded and audited. Also the reference example of stacking the platform
 * annotations: log, authorise, lock per target, transaction, audit row in the transaction.
 */
@Service
@RequiredArgsConstructor
public class EventOperations {
  static final String ACTION_DLQ_REPLAYED = "events.dlq_replayed";
  static final String ACTION_READ_MODEL_REBUILT = "read_model.rebuilt";
  static final String AGGREGATE_TOPIC = "EventTopic";
  static final String AGGREGATE_READ_MODEL = "ReadModel";

  private final DeadLetterReplayer replayer;
  private final List<ReadModelRebuilder> rebuilders;

  /** Re-publishes up to {@code max} dead letters of {@code eventType}. */
  @LogExecution(logArgs = true)
  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.EVENTS_REPLAY)
  @DistributedLock(key = "#eventType", waitFor = "PT2S", leaseFor = "PT5M")
  @Transactional
  @Audited(
      action = ACTION_DLQ_REPLAYED,
      aggregateType = AGGREGATE_TOPIC,
      aggregateId = "#eventType")
  public int replayDeadLetters(RequestContext ctx, String eventType, int max) {
    return replayer.replay(eventType, max);
  }

  @LogExecution(logArgs = true)
  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.READ_MODEL_REBUILD)
  @DistributedLock(key = "#name", leaseFor = "PT30M")
  @Transactional
  @Audited(
      action = ACTION_READ_MODEL_REBUILT,
      aggregateType = AGGREGATE_READ_MODEL,
      aggregateId = "#name")
  public long rebuildReadModel(RequestContext ctx, String name) {
    return rebuilders.stream()
        .filter(r -> r.name().equals(name))
        .findFirst()
        .orElseThrow(() -> new NotFoundException(EventsMessages.READ_MODEL_UNKNOWN.formatted(name)))
        .rebuild(ctx);
  }

  /** The names {@link #rebuildReadModel} takes, for those who may rebuild. */
  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.READ_MODEL_REBUILD)
  public List<String> readModelNames(RequestContext ctx) {
    return rebuilders.stream().map(ReadModelRebuilder::name).sorted().toList();
  }
}
