package io.trellis.identity.domain.feedback;

import java.util.regex.Pattern;

/**
 * The page a piece of feedback was sent from: a path inside the web app and nothing else. It is
 * stored as text for a person to read and is never followed.
 */
public final class PagePath {
  private static final char QUERY = '?';
  private static final char FRAGMENT = '#';
  private static final String ROOT = "/";
  // "//host" and "/\host" are read by browsers as another site.
  private static final String PROTOCOL_RELATIVE = "//";
  private static final char BACKSLASH = '\\';

  // The web app's exam link pages, /t/{code} with or without a language prefix: knowing the code is
  // enough to enter the exam, and administrators read this text.
  private static final Pattern EXAM_LINK_CODE =
      Pattern.compile("^((?:/[a-z]{2}(?:-[A-Z]{2})?)?/t/)[^/]+");
  private static final String MASKED_CODE = "$1:code";

  private PagePath() {}

  /**
   * What of a page address is kept: no query or fragment, where tokens and search text travel, and
   * no exam link code; blank is null.
   */
  public static String withoutSecrets(final String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    int end = 0;
    while (end < raw.length() && raw.charAt(end) != QUERY && raw.charAt(end) != FRAGMENT) {
      end++;
    }
    final String path = raw.substring(0, end);
    return path.isBlank() ? null : EXAM_LINK_CODE.matcher(path).replaceFirst(MASKED_CODE);
  }

  public static boolean isLocalPath(final String path) {
    return path.startsWith(ROOT)
        && !path.startsWith(PROTOCOL_RELATIVE)
        && path.indexOf(BACKSLASH) < 0
        && path.chars()
            .noneMatch(
                character ->
                    Character.isWhitespace(character) || Character.isISOControl(character));
  }
}
