package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.domain.attempt.model.AnswerResponse;

/**
 * A stored answer as marking reads it.
 *
 * @param response null when the stored answer cannot be read
 */
public record MarkingAnswer(Long attemptId, Long questionRevisionId, AnswerResponse response) {}
