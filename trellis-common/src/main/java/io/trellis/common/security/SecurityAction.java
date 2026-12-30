package io.trellis.common.security;

public enum SecurityAction {
  LOGIN,
  REGISTER,
  VERIFY_EMAIL,
  REFRESH,
  LOGOUT,
  FORGOT_PASSWORD,
  RESET_PASSWORD,
  ROLE_GRANT,
  ROLE_REVOKE,
  ROLE_GRANT_LIST,
  COURSE_ACCESS,
  NOTIFICATION_ACCESS,
  QUESTION_SET_ACCESS,
  CLASS_ACCESS,
  VIDEO_TRANSCRIPT_ACCESS,
  AUTHENTICATE,
  REFRESH_REPLAY,
  PREVIEW_START,
  USER_ADMIN,
  /** Reading the audit log, the security events or their settings. */
  AUDIT_ACCESS,
  /** Taking records out as a file. */
  DATA_EXPORT,
  /** Platform settings and operations: sign-in methods, maintenance, replay and rebuild. */
  PLATFORM_ADMIN,
  CAPTION_SOURCE_ACCESS,
  TRANSLATION_PROVIDER_ACCESS,
  VIDEO_MODERATION,
  /** A call only a background worker may make. */
  WORKER_ACCESS
}
