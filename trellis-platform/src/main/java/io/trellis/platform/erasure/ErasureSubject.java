package io.trellis.platform.erasure;

import java.time.Instant;
import java.util.List;

/**
 * The account being erased.
 *
 * @param emails every address the account is known by, so stored replies that carry one can go
 */
public record ErasureSubject(long userId, List<String> emails, Instant now) {
  /** What replaces the name of a deleted account, here and in other people's notices. */
  public static final String DELETED_NAME = "Deleted account";

  /** What replaces free text about a deleted account. */
  public static final String ERASED_TEXT = "[erased]";

  @Override
  public String toString() {
    return "ErasureSubject[userId=" + userId + "]";
  }
}
