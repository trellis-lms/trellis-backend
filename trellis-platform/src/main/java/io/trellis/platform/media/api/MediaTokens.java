package io.trellis.platform.media.api;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the pictures a text shows. A picture is written in the text as {@code ![caption](img:ref)},
 * the web editor's format, so the text stays plain and copies between owners with its pictures.
 */
public final class MediaTokens {
  /** Wider than any ref this API hands out, so a foreign token is reported rather than skipped. */
  private static final Pattern TOKEN =
      Pattern.compile("!\\[[^\\]\\n]*]\\(img:([A-Za-z0-9-]{1,64})\\)");

  private MediaTokens() {}

  /** The refs in {@code texts}, in order of first appearance, each once. */
  public static Set<String> refsIn(final Collection<String> texts) {
    final Set<String> refs = new LinkedHashSet<>();
    for (final String text : texts) {
      if (text == null) {
        continue;
      }
      final Matcher matcher = TOKEN.matcher(text);
      while (matcher.find()) {
        refs.add(matcher.group(1));
      }
    }
    return refs;
  }

  public static Set<String> refsIn(final String... texts) {
    return refsIn(Arrays.asList(texts));
  }
}
