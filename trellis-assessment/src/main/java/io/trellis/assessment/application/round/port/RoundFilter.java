package io.trellis.assessment.application.round.port;

import io.trellis.assessment.api.dto.RoundState;

/** What narrows the teacher's list; a null part narrows nothing. */
public record RoundFilter(RoundState state, Long classId, Long questionSetId, String query) {}
