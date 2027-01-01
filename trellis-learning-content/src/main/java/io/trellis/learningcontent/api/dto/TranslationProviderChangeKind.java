package io.trellis.learningcontent.api.dto;

/** What one entry of the translation provider history says was done. */
public enum TranslationProviderChangeKind {
  ENABLED,
  DISABLED,
  MOVED,
  MODEL,
  LIMITS,
  CHARACTER_LIMIT,
  ROUTING,
  KEY_SAVED,
  KEY_REMOVED
}
