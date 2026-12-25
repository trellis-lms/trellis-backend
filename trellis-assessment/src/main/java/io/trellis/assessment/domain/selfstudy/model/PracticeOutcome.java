package io.trellis.assessment.domain.selfstudy.model;

/** How a question went once: known or missed. */
public record PracticeOutcome(String questionId, boolean known) {}
