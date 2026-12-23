package io.trellis.learningcontent.api.dto;

/** How one call to a source ended. */
public enum CaptionCallOutcome {
  SUCCEEDED,
  NO_CAPTIONS,
  BLOCKED,
  RATE_LIMITED,
  TIMEOUT,
  FAILED
}
