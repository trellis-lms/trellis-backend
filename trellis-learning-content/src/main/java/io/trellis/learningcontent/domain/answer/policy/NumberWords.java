package io.trellis.learningcontent.domain.answer.policy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

/**
 * Number words from 0 to 100 of the languages where a comparison may write them as digits, read
 * from {@code answer/number-words.tsv}. Forms of one value are listed together although they are
 * not said alike ("dois", "duas"): a comparison only ever matches them with digits, never each
 * other.
 */
final class NumberWords {
  private static final String RESOURCE = "/answer/number-words.tsv";
  private static final String COMMENT = "#";
  private static final String TAB = "\t";
  private static final int FIELDS = 3;
  private static final BigInteger LARGEST_NUMBER = BigInteger.valueOf(100);

  private static final Map<String, List<Entry>> WORDS = load();
  private static final Map<String, Matcher> MATCHERS = new ConcurrentHashMap<>();

  private NumberWords() {}

  /** One form of a number. */
  record Entry(String word, int value) {}

  /** A number written in digits: what it replaced, by the place in the source where it starts. */
  record Written(String digits, String words) {}

  record Result(TracedText traced, Map<Integer, Written> written) {}

  static boolean has(final String language) {
    return WORDS.containsKey(language);
  }

  static List<Entry> of(final String language) {
    return WORDS.getOrDefault(language, List.of());
  }

  /**
   * The values from 0 to 100 that a text writes in digits: whole numbers only, neither half of
   * "1.5" or "7:30" counts.
   */
  static Set<Integer> digitValuesIn(final String value) {
    final Set<Integer> found = new HashSet<>();
    for (final Runs.Run run : Runs.of(value, Chars::isNumber)) {
      final boolean fraction =
          isSeparator(Chars.before(value, run.start()))
              && Chars.isNumber(Chars.before(value, run.start() - 1));
      final boolean whole =
          isSeparator(Chars.at(value, run.end())) && Chars.isNumber(Chars.at(value, run.end() + 1));
      final String digits = run.of(value);
      if (!fraction && !whole && isAsciiNumber(digits)) {
        final BigInteger number = new BigInteger(digits);
        if (number.compareTo(LARGEST_NUMBER) <= 0) {
          found.add(number.intValue());
        }
      }
    }
    return found;
  }

  /**
   * Writes in digits each number word whose value is in {@code wanted}. {@code spelt} puts a word
   * of the table the way the text being searched has already been rewritten.
   */
  static Result writeAsDigits(
      final TracedText text,
      final String language,
      final Set<Integer> wanted,
      final UnaryOperator<String> spelt) {
    final Map<Integer, Written> written = new HashMap<>();
    if (!has(language) || wanted.isEmpty()) {
      return new Result(text, written);
    }
    final Matcher matcher =
        MATCHERS.computeIfAbsent(language, key -> Matcher.of(WORDS.get(key), spelt));
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final String match = matcher.matchAt(value, i);
      if (match == null) {
        i += Character.charCount(value.codePointAt(i));
        continue;
      }
      final Integer number = matcher.values().get(match);
      if (number != null && wanted.contains(number)) {
        final String digits = String.valueOf(number);
        written.put(text.from(i), new Written(digits, match));
        rewrite.replace(i, i + match.length(), digits);
      }
      i += match.length();
    }
    return new Result(rewrite.done(), written);
  }

  private static boolean isSeparator(final int codePoint) {
    return codePoint == '.' || codePoint == ',' || codePoint == ':';
  }

  private static boolean isAsciiNumber(final String text) {
    return text.chars().allMatch(Chars::isAsciiDigit);
  }

  private static boolean isWordPart(final int codePoint) {
    return Chars.isLetterMarkOrNumber(codePoint) || codePoint == Chars.APOSTROPHE;
  }

  /** The words longest first, so that "veintiuno" is not read as "veinte". */
  private record Matcher(List<String> longestFirst, Map<String, Integer> values) {
    static Matcher of(final List<Entry> entries, final UnaryOperator<String> spelt) {
      final Map<String, Integer> values = new LinkedHashMap<>();
      for (final Entry entry : entries) {
        values.put(spelt.apply(entry.word()), entry.value());
      }
      final List<String> words = new ArrayList<>(values.keySet());
      words.sort(Comparator.comparingInt(String::length).reversed());
      return new Matcher(List.copyOf(words), Map.copyOf(values));
    }

    String matchAt(final String value, final int start) {
      if (isWordPart(Chars.before(value, start))) {
        return null;
      }
      for (final String word : longestFirst) {
        if (!word.isEmpty()
            && value.startsWith(word, start)
            && !isWordPart(Chars.at(value, start + word.length()))) {
          return word;
        }
      }
      return null;
    }
  }

  private static Map<String, List<Entry>> load() {
    final Map<String, List<Entry>> words = new LinkedHashMap<>();
    try (InputStream in = NumberWords.class.getResourceAsStream(RESOURCE);
        BufferedReader reader =
            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        if (line.isEmpty() || line.startsWith(COMMENT)) {
          continue;
        }
        final String[] fields = line.split(TAB, FIELDS);
        words
            .computeIfAbsent(fields[0], key -> new ArrayList<>())
            .add(new Entry(fields[1], Integer.parseInt(fields[2])));
      }
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    words.replaceAll((language, entries) -> List.copyOf(entries));
    return Map.copyOf(words);
  }
}
