package io.trellis.platform.media.api;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;

/**
 * Signed read links for a module that shows one picture to many people at once and has already
 * decided they may see it. No {@link MediaAccessPolicy} is asked: the caller is the authority.
 */
public interface MediaLinks {
  /** As {@link #linksTo(Collection, Duration)}, living as long as any other read link. */
  Map<String, Link> linksTo(Collection<String> refs);

  /** By ref; refs that are no stored, ready picture are absent. */
  Map<String, Link> linksTo(Collection<String> refs, Duration ttl);

  /** Width and height are null when the picture's header did not say. */
  record Link(String url, Instant expiresAt, Integer width, Integer height) {}
}
