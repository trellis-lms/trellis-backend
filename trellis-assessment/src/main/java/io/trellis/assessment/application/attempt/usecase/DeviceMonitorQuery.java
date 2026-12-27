package io.trellis.assessment.application.attempt.usecase;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.DeviceMonitorFilter;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import java.time.Instant;

/** The filters of the device monitor, all combined. */
public record DeviceMonitorQuery(
    String roundId, String round, String person, DeviceEventKind kind, Instant from, Instant to) {
  /** Far outside any real event, and well inside what the database can hold. */
  private static final Instant EARLIEST = Instant.parse("1970-01-01T00:00:00Z");

  private static final Instant LATEST = Instant.parse("9999-01-01T00:00:00Z");

  public DeviceMonitorQuery {
    roundId = textOf(roundId);
    round = textOf(round);
    person = textOf(person);
  }

  /** Without the person, whose seats need the names first. */
  DeviceMonitorFilter toFilter(final Long ownerId) {
    if (outOfRange(from) || outOfRange(to)) {
      throw AssessmentErrors.deviceMonitorTimeRange();
    }
    // A text that is no id matches nothing, as an unknown id would.
    final Long id = roundId == null ? null : Caller.parseId(roundId).orElse(0L);
    return new DeviceMonitorFilter(ownerId, id, round, null, kind, from, to);
  }

  private static String textOf(final String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }

  private static boolean outOfRange(final Instant time) {
    return time != null && (time.isBefore(EARLIEST) || time.isAfter(LATEST));
  }
}
