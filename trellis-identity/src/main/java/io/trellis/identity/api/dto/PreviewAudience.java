package io.trellis.identity.api.dto;

/**
 * Whom a preview shows a resource to. {@code INSTRUCTOR} is part of the wire vocabulary now so the
 * contract does not change when the administrator's read-only instructor lens arrives (phase P5b);
 * until then starting one is refused.
 */
public enum PreviewAudience {
  LEARNER,
  INSTRUCTOR
}
