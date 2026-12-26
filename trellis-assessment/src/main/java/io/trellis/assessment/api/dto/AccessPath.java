package io.trellis.assessment.api.dto;

/** A way into an exam. Any one is enough to read it; only {@link #OWNER} may change it. */
public enum AccessPath {
  OWNER,
  SHARED,
  ENROLLMENT
}
