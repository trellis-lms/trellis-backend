package io.trellis.learningcontent.domain.video.policy;

import com.ibm.icu.text.BreakIterator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.domain.video.model.TypedBlank;
import java.util.List;

/**
 * Where the blanks of a fill-in answer may lie in the sentence the server holds. The page picks
 * them; the server only makes sure each one covers whole characters of that sentence, holds words
 * and no outer space, and that they neither overlap nor run out of order.
 */
public final class PracticeBlankRules {
  public static final int MAX_BLANKS = 3;
  public static final int MAX_TYPED_LENGTH = 1_000;

  private static final String FIELD = "blanks";

  private PracticeBlankRules() {}

  public static void check(
      final String sentence,
      final List<TypedBlank> blanks,
      final String invalidCode,
      final String tooManyCode,
      final Violations violations) {
    violations.check(
        !blanks.isEmpty() && blanks.size() <= MAX_BLANKS,
        FIELD,
        tooManyCode,
        "a fill-in answer has 1 to " + MAX_BLANKS + " blanks");
    final BreakIterator characters = BreakIterator.getCharacterInstance();
    characters.setText(sentence);
    int previousEnd = 0;
    boolean valid = true;
    for (final TypedBlank blank : blanks) {
      final boolean fits =
          blank != null
              && blank.typed() != null
              && blank.typed().length() <= MAX_TYPED_LENGTH
              && blank.start() >= previousEnd
              && blank.end() > blank.start()
              && blank.end() <= sentence.length()
              && characters.isBoundary(blank.start())
              && characters.isBoundary(blank.end())
              && !Character.isWhitespace(sentence.charAt(blank.start()))
              && !Character.isWhitespace(sentence.charAt(blank.end() - 1));
      valid &= fits;
      if (!fits) {
        break;
      }
      previousEnd = blank.end();
    }
    violations.check(
        valid,
        FIELD,
        invalidCode,
        "each blank must cover whole characters of the sentence, in order, without overlap");
  }

  /** Whether the learner wrote anything at all: a fill-in only revealed is not recorded. */
  public static boolean isAnswered(final List<TypedBlank> blanks) {
    return blanks.stream()
        .anyMatch(blank -> blank != null && blank.typed() != null && !blank.typed().isBlank());
  }
}
