package io.trellis.learningcontent.domain.wordmeaning.policy;

import io.trellis.learningcontent.domain.review.policy.SentenceKeys;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaningKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The normalised forms under which an answer is stored, so that spellings of one thing share it.
 */
public final class WordKeys {
  private static final Pattern EDGES =
      Pattern.compile("^[^\\p{L}\\p{M}\\p{N}]+|[^\\p{L}\\p{M}\\p{N}]+$");
  private static final Pattern SPACES = Pattern.compile("\\s+");
  private static final String SPACE = " ";
  private static final String DIGEST = "SHA-256";

  private WordKeys() {}

  public static String wordOf(final String surface) {
    final String normalized =
        Normalizer.normalize(surface, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    return SPACES.matcher(EDGES.matcher(normalized).replaceAll("")).replaceAll(SPACE);
  }

  /** Whether the word is one the line really says; punctuation and case do not count. */
  public static boolean isInLine(final String word, final String line) {
    final String key = SentenceKeys.of(word);
    return !key.isEmpty() && SentenceKeys.of(line).contains(key);
  }

  public static WordMeaningKey keyOf(
      final String word,
      final String line,
      final String sourceLanguage,
      final String targetLanguage) {
    return new WordMeaningKey(
        wordOf(word), digest(SentenceKeys.of(line)), sourceLanguage, targetLanguage);
  }

  private static String digest(final String text) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance(DIGEST).digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (final NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
