package io.trellis.assessment.domain.mistake.model;

import java.util.List;

/**
 * What the student gave. For a single, multiple or true/false question {@code optionIds} are the
 * ones chosen; for statements, those judged true. One of the two is null.
 */
public record MistakeAnswer(List<String> optionIds, String text) {}
