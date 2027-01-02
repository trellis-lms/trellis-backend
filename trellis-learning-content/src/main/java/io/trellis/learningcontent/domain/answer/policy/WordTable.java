package io.trellis.learningcontent.domain.answer.policy;

import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.UnaryOperator;

/** Whole words written another way: each word that is a key of the table becomes its value. */
final class WordTable implements UnaryOperator<TracedText> {
  private final Map<String, String> spellings;
  private final IntPredicate wordPart;

  /**
   * @param wordPart what a word is made of; the table only replaces a word that starts and ends
   *     where such characters do
   */
  WordTable(final Map<String, String> spellings, final IntPredicate wordPart) {
    this.spellings = Map.copyOf(spellings);
    this.wordPart = wordPart;
  }

  @Override
  public TracedText apply(final TracedText text) {
    final TracedText.Rewrite rewrite = text.rewrite();
    for (final Runs.Run run : Runs.of(text.value(), wordPart)) {
      final String spelled = spellings.get(run.of(text.value()));
      if (spelled != null) {
        rewrite.replace(run.start(), run.end(), spelled);
      }
    }
    return rewrite.done();
  }
}
