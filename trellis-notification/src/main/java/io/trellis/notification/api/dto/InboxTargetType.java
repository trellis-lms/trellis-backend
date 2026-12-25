package io.trellis.notification.api.dto;

/** What an inbox item points to; the web builds its own link from this and the target id. */
public enum InboxTargetType {
  CLASS,
  EXAM_ROUND,
  VIDEO_ASSIGNMENT,
  EXAM_ATTEMPT,
  CLASS_POST,
  LIVE_CHALLENGE
}
