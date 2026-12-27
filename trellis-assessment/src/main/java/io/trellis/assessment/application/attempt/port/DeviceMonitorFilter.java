package io.trellis.assessment.application.attempt.port;

import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import java.time.Instant;
import java.util.Set;

/**
 * All conditions apply together; a null one does not.
 *
 * @param ownerId only rounds of this teacher, or null for every round
 * @param seatKeys only these people, as {@code Taker.seatKey()}
 * @param kind events only
 * @param from events only, inclusive
 * @param to events only, exclusive
 */
public record DeviceMonitorFilter(
    Long ownerId,
    Long roundId,
    String roundName,
    Set<Long> seatKeys,
    DeviceEventKind kind,
    Instant from,
    Instant to) {
  public DeviceMonitorFilter onlyPeople(final Set<Long> people) {
    return new DeviceMonitorFilter(ownerId, roundId, roundName, people, kind, from, to);
  }
}
