package io.trellis.assessment.domain.attempt.model;

/**
 * One answer a student sends.
 *
 * @param baseVersion the version the student's screen was based on, 0 for an unanswered question
 */
public record AnswerChange(String questionRevisionId, AnswerResponse response, Long baseVersion) {}
