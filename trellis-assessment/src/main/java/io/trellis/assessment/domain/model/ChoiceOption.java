package io.trellis.assessment.domain.model;

/**
 * One option of a choice item. The id is chosen by the author and never changes, so a stored answer
 * or key keeps pointing at the same option when the text or the order is edited.
 */
public record ChoiceOption(String id, String text) {}
