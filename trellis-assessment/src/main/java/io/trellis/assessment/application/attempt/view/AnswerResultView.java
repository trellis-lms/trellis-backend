package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * What became of one sent answer. A stale one was not stored: it carries the stored answer instead,
 * with version 0 and no response when there is none.
 */
public record AnswerResultView(
    @NotNull String questionRevisionId,
    AnswerResponse response,
    long version,
    Instant savedAt,
    boolean stale) {}
