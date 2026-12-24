package io.trellis.learningcontent.domain.review.policy;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Text with accents and case removed ({@code "Đồ ăn"} → {@code "do an"}), so the word list finds a
 * card whichever way the learner types it.
 */
public final class SearchText {
  public static final int MAX_LENGTH = 4_000;
  private static final Pattern MARKS = Pattern.compile("\\p{M}+");
  private static final Pattern SPACES = Pattern.compile("\\s+");
  private static final String SPACE = " ";
  private static final char D_WITH_STROKE = 'đ';
  private static final char D = 'd';

  private SearchText() {}

  public static String of(final String text) {
    final String decomposed =
        Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
    final String folded = MARKS.matcher(decomposed).replaceAll("").replace(D_WITH_STROKE, D);
    return SPACES.matcher(folded).replaceAll(SPACE).trim();
  }

  /** The searchable parts of a card in one bounded string. */
  public static String ofParts(final String... parts) {
    final String joined =
        Stream.of(parts)
            .filter(Objects::nonNull)
            .map(SearchText::of)
            .filter(part -> !part.isEmpty())
            .collect(Collectors.joining(SPACE));
    return joined.length() <= MAX_LENGTH ? joined : joined.substring(0, MAX_LENGTH);
  }
}
