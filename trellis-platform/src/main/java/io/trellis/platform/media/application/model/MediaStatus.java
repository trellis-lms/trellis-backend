package io.trellis.platform.media.application.model;

/** A picture is PENDING from the upload request until its bytes pass the check, then READY. */
public enum MediaStatus {
  PENDING,
  READY
}
