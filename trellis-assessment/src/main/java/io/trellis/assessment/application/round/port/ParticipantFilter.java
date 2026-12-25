package io.trellis.assessment.application.round.port;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.domain.round.model.Taker;
import java.util.Set;

/**
 * What the seats are narrowed to; a null or empty part narrows nothing, except {@code within},
 * where empty leaves no seat.
 */
public record ParticipantFilter(
    Set<Taker> within,
    RoundSeatEntry entry,
    Set<RoundParticipantStatus> statuses,
    Set<PaperStatus> paperStatuses,
    boolean withoutVoided) {}
