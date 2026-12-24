package io.trellis.assessment.api;

import io.trellis.assessment.api.dto.RoundStandingState;
import java.time.Instant;

/**
 * @param firstHandedInAt when the first paper was handed in; set only for {@code HANDED_IN}, so
 *     that another attempt never moves it
 */
public record RoundStanding(RoundStandingState state, Instant firstHandedInAt) {}
