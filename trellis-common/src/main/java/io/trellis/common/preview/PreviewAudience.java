package io.trellis.common.preview;

/**
 * Whom a preview shows a resource to. {@code INSTRUCTOR} is part of the wire vocabulary now so the
 * contract does not change when the administrator's read-only instructor lens arrives (phase P5b);
 * until then starting one is refused.
 *
 * <p>Lives in common because the request context carries it: identity stores previews, the platform
 * authorizes through them, and neither may import the other.
 */
public enum PreviewAudience {
  LEARNER,
  INSTRUCTOR
}
