package io.trellis.assessment.domain.gradebook.policy;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** The form in which names are searched and ordered: lower case, without Vietnamese marks. */
public final class SearchFold {
  private static final Pattern MARKS = Pattern.compile("\\p{M}+");

  /** A letter of its own, which decomposition leaves alone. */
  private static final char D_WITH_STROKE = 'đ';

  private SearchFold() {}

  public static String fold(final String text) {
    final String decomposed =
        Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
    return MARKS.matcher(decomposed).replaceAll("").replace(D_WITH_STROKE, 'd');
  }
}
