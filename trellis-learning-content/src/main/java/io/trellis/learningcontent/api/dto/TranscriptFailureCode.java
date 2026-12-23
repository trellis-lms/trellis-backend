package io.trellis.learningcontent.api.dto;

/** Why a transcript could not be produced; the worker reports it and clients branch on it. */
public enum TranscriptFailureCode {
  /** The video has no caption track at all. Permanent. */
  NO_CAPTIONS,
  /** Removed, private or otherwise not viewable. Permanent. */
  VIDEO_UNAVAILABLE,
  /** Age or sign-in gate. Permanent for an anonymous worker. */
  LOGIN_REQUIRED,
  /** The video has captions, but not in the requested language (or it cannot be translated). */
  LANGUAGE_UNAVAILABLE,
  /** The upstream refused this client (rate limit or address block). Transient. */
  UPSTREAM_BLOCKED,
  /** The upstream failed unexpectedly. Transient. */
  UPSTREAM_ERROR,
  /** The source asked this client to slow down. Transient. */
  RATE_LIMITED,
  /** The source did not answer in time. Transient. */
  TIMEOUT,
  /** The source returned only part of the captions. Transient. */
  INCOMPLETE,
  /** The owner does not allow the video to be embedded. Permanent. */
  EMBED_DISABLED
}
