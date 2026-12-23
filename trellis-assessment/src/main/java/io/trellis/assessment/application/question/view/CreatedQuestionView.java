package io.trellis.assessment.application.question.view;

/**
 * What creating returns. Only the id: the result is kept for {@code Idempotency-Key} replays, and
 * that record must not hold an answer.
 */
public record CreatedQuestionView(String id) {}
