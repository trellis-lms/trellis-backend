package io.trellis.platform.media.api;

import java.util.Collection;
import java.util.Map;

/**
 * Gives a person their own copies of pictures, for content that moves to them. It decides no
 * access: the caller must have let the person read the content the refs came from. Called inside
 * the module's own transaction; a rollback leaves no row behind.
 */
public interface MediaCopies {

  /**
   * Copies the ready pictures behind {@code refs} to {@code userId} and answers the new ref of
   * each. A ref that names no ready picture fails with a 422 {@code MEDIA_NOT_FOUND}.
   */
  Map<String, String> copy(Long userId, Collection<String> refs);
}
