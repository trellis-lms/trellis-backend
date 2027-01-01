package io.trellis.learningcontent.api.dto;

/** Why a provider does not answer for now, although its key is good. */
public enum TranslationProviderLimit {
  /** A rate or quota limit, which lifts by itself. */
  RATE_LIMIT,
  /** The account has no money left. */
  NO_CREDIT,
  /** The provider's service is too busy, which passes by itself. */
  OVERLOADED
}
