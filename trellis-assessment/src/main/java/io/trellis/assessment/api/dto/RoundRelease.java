package io.trellis.assessment.api.dto;

/** When a part of a result may be released: never, once graded, after closing, or from a score. */
public enum RoundRelease {
  NEVER,
  FINAL,
  CLOSED,
  THRESHOLD
}
