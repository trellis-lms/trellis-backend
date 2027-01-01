package io.trellis.learningcontent.api.dto;

/** What one tiny call to a provider said about its saved key and a model. */
public enum TranslationProviderTestOutcome {
  OK,
  KEY_REFUSED,
  QUOTA_EXHAUSTED,
  MODEL_UNKNOWN,
  UNREACHABLE,
  FAILED,
  /** Nothing was sent: this month's character limit would be passed. */
  CAP_REACHED
}
