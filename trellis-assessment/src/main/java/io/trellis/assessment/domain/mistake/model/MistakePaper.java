package io.trellis.assessment.domain.mistake.model;

import java.time.Instant;

/**
 * From when each part of one released exam paper may be shown in the notebook. A null time means it
 * stays shut as things stand.
 *
 * @param partial only the questions answered right ever show their key
 */
public record MistakePaper(
    Long attemptId,
    Long roundId,
    Long learnerId,
    boolean partial,
    Instant keyFrom,
    Instant responsesFrom,
    Instant explanationsFrom) {}
