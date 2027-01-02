package io.trellis.learningcontent.domain.answer.policy;

import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Letters written another way, one code point at a time: spellings a keyboard without them gives.
 */
final class LetterTable implements UnaryOperator<TracedText> {
  private final Map<Integer, String> letters;

  LetterTable(final Map<Integer, String> letters) {
    this.letters = Map.copyOf(letters);
  }

  @Override
  public TracedText apply(final TracedText text) {
    return text.mapCodePoints(letters::get);
  }
}
