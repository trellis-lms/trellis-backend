package io.trellis.assessment.application.round.port;

import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.Map;

/**
 * The seats of one round a statement reads, judged at {@code now}.
 *
 * @param sortNames each seat with the text it is ordered by; names are owned by other modules
 * @param idle what a seat that never started reads as, which follows the round's state
 */
public record ParticipantScope(
    Long roundId, Map<Taker, String> sortNames, RoundParticipantStatus idle, Instant now) {}
