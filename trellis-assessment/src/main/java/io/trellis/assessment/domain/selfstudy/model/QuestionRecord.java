package io.trellis.assessment.domain.selfstudy.model;

/** Every turn of one question, summed up: how the latest went and how often it was missed. */
public record QuestionRecord(Long setId, String questionId, boolean latestKnown, int misses) {}
