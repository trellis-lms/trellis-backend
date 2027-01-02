package io.trellis.learningcontent.domain.answer.model;

/** How many expected and given units one step takes from the positions reached so far. */
public record AlignmentStep(StepKind kind, int expected, int given) {}
