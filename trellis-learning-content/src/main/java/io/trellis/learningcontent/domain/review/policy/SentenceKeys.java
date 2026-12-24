package io.trellis.learningcontent.domain.review.policy;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The key two spellings of one sentence share: NFC, lower case, each run of characters that are
 * neither letters nor digits as one space, trimmed. The web's {@code sentenceKey}; a changed word
 * makes another key.
 */
public final class SentenceKeys {
  private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");
  private static final String SPACE = " ";

  private SentenceKeys() {}

  public static String of(final String sentence) {
    final String normalized = Normalizer.normalize(sentence, Normalizer.Form.NFC);
    return SEPARATORS.matcher(normalized.toLowerCase(Locale.ROOT)).replaceAll(SPACE).trim();
  }
}
