package io.trellis.learningcontent.api.dto;

/** Why the worker could not compute readings; it reports it and clients branch on it. */
public enum ReadingFailureCode {
  /**
   * The text is in a script that has no readings yet (Traditional Chinese under plain zh). Asked
   * again only by a newer engine version.
   */
  UNSUPPORTED_SCRIPT,
  /** The answer could not be built within the limits of a result. Retried after the delay. */
  OUTPUT_INVALID,
  /** The reading engine failed. Retried after the delay. */
  ENGINE_ERROR
}
