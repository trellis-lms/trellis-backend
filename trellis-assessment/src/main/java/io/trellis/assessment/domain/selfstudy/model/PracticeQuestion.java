package io.trellis.assessment.domain.selfstudy.model;

import io.trellis.assessment.api.dto.MistakeKind;

/**
 * One question of a practice set. The content is the browser's canonical form of the question; the
 * id stays with it for as long as the content stays the same. {@code kind} and {@code explanation}
 * are what the browser read from the text, null in sets saved without them.
 */
public record PracticeQuestion(String id, String content, MistakeKind kind, String explanation) {
  public PracticeQuestion(final String id, final String content) {
    this(id, content, null, null);
  }

  public PracticeQuestion described(final MistakeKind stated, final String why) {
    return new PracticeQuestion(id, content, stated, why);
  }
}
