package io.trellis.assessment.domain.question.model;

import java.time.Instant;

/** One immutable revision of a question. Exams pin this id, so it is never changed. */
public record QuestionRevision(
    Long id, Long questionId, int number, QuestionBody body, Instant createdAt) {}
