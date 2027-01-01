package io.trellis.learningcontent.api.security;

/**
 * Rate-limit policy ids of the video endpoints. Every policy is keyed by the authenticated actor
 * ({@code VideoRateLimitConfiguration}); the endpoints are not anonymous.
 */
public final class VideoRateLimitPolicies {
  private VideoRateLimitPolicies() {}

  /** Transcript requests, per signed-in actor. */
  public static final String REQUEST = "video-transcript-request";

  /** Translation uploads, per signed-in actor. */
  public static final String TRANSLATE = "video-transcript-translation";

  /** Server translation requests, per signed-in actor. */
  public static final String TRANSLATION_REQUEST = "video-transcript-translation-request";

  /** Reading requests, per signed-in actor. */
  public static final String READINGS_REQUEST = "video-transcript-readings-request";

  /** Practice answers, per signed-in actor. */
  /** A student's writes while working through an assigned lesson. */
  public static final String ASSIGNMENT_PROGRESS = "video-assignment-progress";

  /** A teacher's reminders about a video assignment. */
  public static final String ASSIGNMENT_REMINDER = "video-assignment-reminder";

  public static final String PRACTICE_ANSWER = "video-practice-answer";

  /** Library and note writes (open, remove, add, edit, delete), per signed-in actor. */
  public static final String LIBRARY_WRITE = "video-library-write";

  /** Resume-position saves, per signed-in actor: the player sends one every few seconds. */
  public static final String POSITION = "video-library-position";

  /** The one-time import of browser data, per signed-in actor. */
  public static final String LIBRARY_IMPORT = "video-library-import";

  /** Video lesson writes, draft autosaves included, per signed-in actor. */
  public static final String LESSON_WRITE = "video-lesson-write";

  /** An admin hiding or showing public videos, per signed-in admin. */
  public static final String PUBLIC_MODERATION = "video-public-moderation";

  /** Writes of the caption source screen, per signed-in admin. */
  public static final String CAPTION_ADMIN = "video-caption-admin";

  /** Writes of the translation provider screen, per signed-in admin. */
  public static final String TRANSLATION_ADMIN = "video-translation-admin";

  /** Word lookups, per signed-in actor: one that is not stored yet calls a paid provider. */
  public static final String WORD_MEANING = "video-word-meaning";

  /** An admin testing a translation key, which calls the provider, per signed-in admin. */
  public static final String TRANSLATION_TEST = "video-translation-test";
}
