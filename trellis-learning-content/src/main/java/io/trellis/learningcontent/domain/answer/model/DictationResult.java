package io.trellis.learningcontent.domain.answer.model;

import java.util.List;

/** The sentence word by word and the share of it written right, from 0 to 100. */
public record DictationResult(List<DictationToken> tokens, int accuracy) {
  public DictationResult {
    tokens = List.copyOf(tokens);
  }
}
