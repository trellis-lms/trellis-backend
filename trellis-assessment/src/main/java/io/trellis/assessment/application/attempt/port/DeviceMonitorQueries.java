package io.trellis.assessment.application.attempt.port;

import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read side of the device monitor. No row carries a session or a device. */
public interface DeviceMonitorQueries {

  record EventRow(
      Long id,
      Instant at,
      DeviceEventKind kind,
      Taker taker,
      Long roundId,
      String roundName,
      Long actorId,
      String reason) {}

  record LockRow(
      Long attemptId,
      Taker taker,
      Long roundId,
      String roundName,
      Long roundOwnerId,
      Instant startedAt,
      Instant deadlineAt,
      boolean recoveryPending) {}

  /** Newest first. */
  CursorPage<EventRow> events(DeviceMonitorFilter filter, String after, int limit);

  /** Running papers that can still be written, newest binding first. */
  CursorPage<LockRow> locks(DeviceMonitorFilter filter, Instant now, String after, int limit);

  /** Everyone the event list could show, whatever the person filter says. */
  Set<Taker> eventPeople(DeviceMonitorFilter filter);

  /** Everyone the lock list could show, whatever the person filter says. */
  Set<Taker> lockPeople(DeviceMonitorFilter filter, Instant now);

  /** The classes each round was given to; a round with none is absent. */
  Map<Long, List<Long>> classIdsOf(Collection<Long> roundIds);
}
