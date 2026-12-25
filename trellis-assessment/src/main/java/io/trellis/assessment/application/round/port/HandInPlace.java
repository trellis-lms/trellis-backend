package io.trellis.assessment.application.round.port;

import java.time.Instant;

/** Where a round stands among a student's results: its last handed-in paper's time, then its id. */
public record HandInPlace(Instant handedInAt, long roundId) {}
