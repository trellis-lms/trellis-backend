package io.trellis.assessment.domain.attempt.model;

import java.time.Instant;

/** The stored answer to one question of an attempt; a save must name its version to replace it. */
public record AttemptAnswer(
    Long questionRevisionId, AnswerResponse response, long version, Instant savedAt) {}
