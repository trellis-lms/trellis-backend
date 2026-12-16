package io.trellis.assessment.domain.model;

/** The answer key of a pair item: the left entry and the right entry that belong together. */
public record PairMatch(String leftEntryId, String rightEntryId) {}
