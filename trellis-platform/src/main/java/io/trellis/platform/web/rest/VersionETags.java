package io.trellis.platform.web.rest;

import io.trellis.common.error.ErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.web.error.WebMessages;

/** The aggregate version as a strong ETag ({@code "7"}), and back from {@code If-Match}. */
public final class VersionETags {
  private static final String WEAK_PREFIX = "W/";
  private static final int MAX_VERSION_DIGITS = 18;

  private VersionETags() {}

  public static String of(final long version) {
    return "\"" + version + "\"";
  }

  /** Accepts weak tags too: a proxy may weaken the tag without changing its version. */
  public static long parse(final String ifMatch, final ErrorCode invalidPrecondition) {
    String tag = ifMatch == null ? "" : ifMatch.trim();
    if (tag.startsWith(WEAK_PREFIX)) {
      tag = tag.substring(WEAK_PREFIX.length());
    }

    final int digitCount = tag.length() - 2;
    if (digitCount < 1
        || digitCount > MAX_VERSION_DIGITS
        || tag.charAt(0) != '"'
        || tag.charAt(tag.length() - 1) != '"') {
      throw invalidTag(invalidPrecondition);
    }

    final String version = tag.substring(1, tag.length() - 1);
    for (int index = 0; index < version.length(); index++) {
      final char digit = version.charAt(index);
      if (digit < '0' || digit > '9') {
        throw invalidTag(invalidPrecondition);
      }
    }

    return Long.parseLong(version);
  }

  private static TrellisException invalidTag(final ErrorCode invalidPrecondition) {
    return new TrellisException(invalidPrecondition, WebMessages.IF_MATCH_NOT_SINGLE_ETAG);
  }
}
