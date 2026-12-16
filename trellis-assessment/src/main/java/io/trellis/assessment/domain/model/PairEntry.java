package io.trellis.assessment.domain.model;

/** One entry on the left or the right of a pair item; the id is stable like an option id. */
public record PairEntry(String id, String text) {}
