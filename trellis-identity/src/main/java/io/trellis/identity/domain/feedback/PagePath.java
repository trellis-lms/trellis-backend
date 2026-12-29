package io.trellis.identity.domain.feedback;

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

  private PagePath() {}

  /** Drops the query and the fragment, where tokens and search text travel; blank is null. */
  public static String withoutQueryAndFragment(final String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    int end = 0;
    while (end < raw.length() && raw.charAt(end) != QUERY && raw.charAt(end) != FRAGMENT) {
      end++;
    }
    final String path = raw.substring(0, end);
    return path.isBlank() ? null : path;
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
