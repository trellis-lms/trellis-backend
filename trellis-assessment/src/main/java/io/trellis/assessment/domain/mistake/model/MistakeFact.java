package io.trellis.assessment.domain.mistake.model;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSource;
import java.time.Instant;

/**
 * One answer to one item, with what identifies the item. Stored once per item and {@code eventKey}.
 *
 * @param itemKey what makes two answers answers of the same item, within learner and source
 * @param contextType where it happened; null for an answer given from the notebook
 * @param attemptId the exam paper it is part of, which decides when it may be seen
 * @param keyMayShow false for a question whose key stays hidden even once keys are open
 */
public record MistakeFact(
    Long learnerId,
    MistakeSource source,
    String itemKey,
    MistakeKind kind,
    Long questionRevisionId,
    Long setId,
    String questionId,
    MistakeSnapshot snapshot,
    String searchText,
    String eventKey,
    boolean correct,
    MistakeAnswer answer,
    Instant occurredAt,
    MistakeSource contextType,
    String contextId,
    String contextTitle,
    Long attemptId,
    boolean keyMayShow) {}
