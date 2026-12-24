package io.trellis.platform.media.api;

import java.util.Collection;
import java.util.Map;

/**
 * How a module records which pictures its content shows. Called inside the module's own
 * transaction, so the references change together with the content or not at all.
 */
public interface MediaReferences {

  /**
   * Replaces every reference of {@code owner} with {@code refsByField}: the refs read from the
   * content's text by {@link MediaTokens}. Each ref must name a ready picture of {@code userId};
   * otherwise nothing is written and a 422 {@code MEDIA_NOT_FOUND} names the first bad ref.
   */
  void replace(
      Long userId, MediaOwner owner, Map<MediaField, ? extends Collection<String>> refsByField);
}
