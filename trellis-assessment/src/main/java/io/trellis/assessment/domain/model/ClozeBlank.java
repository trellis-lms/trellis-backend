package io.trellis.assessment.domain.model;

import java.util.List;

/**
 * The answer key of one blank of a cloze item. The blank sits in the text as a {@code {{id}}}
 * marker; any of the accepted answers is correct after normalization.
 */
public record ClozeBlank(String id, List<String> acceptedAnswers) {}
