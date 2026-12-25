package io.trellis.assessment.domain.livechallenge.model;

import java.time.Instant;

/** One question of a room and when it was open. A voided question counts for nobody. */
public record LiveQuestionSlot(
    int position,
    Long questionRevisionId,
    Instant openedAt,
    Instant closesAt,
    Instant closedAt,
    boolean voided) {}
