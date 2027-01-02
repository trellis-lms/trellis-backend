package io.trellis.learningcontent.domain.answer.policy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Traditional to Simplified Chinese, one character to one character, read from {@code
 * answer/han-simplified.tsv} (ICU "Hant-Hans", Unicode License v3).
 */
final class HanSimplified {
  private static final String RESOURCE = "/answer/han-simplified.tsv";
  private static final String COMMENT = "#";
  private static final String TAB = "\t";

  private static final Map<Integer, String> SIMPLIFIED = load();

  private HanSimplified() {}

  /** The simplified form, or null when the character has none of its own. */
  static String of(final int codePoint) {
    return SIMPLIFIED.get(codePoint);
  }

  private static Map<Integer, String> load() {
    final Map<Integer, String> simplified = new HashMap<>();
    try (InputStream in = HanSimplified.class.getResourceAsStream(RESOURCE);
        BufferedReader reader =
            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        if (line.isEmpty() || line.startsWith(COMMENT)) {
          continue;
        }
        final String[] pair = line.split(TAB, 2);
        simplified.put(pair[0].codePointAt(0), pair[1]);
      }
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    return Map.copyOf(simplified);
  }
}
