package io.trellis.learningcontent.api.error;

/** Exception and precondition messages of trellis-learning-content. */
public final class LearningContentMessages {
  private LearningContentMessages() {}

  public static final String CAPTION_POLICY_CONFLICT =
      "The caption sources were saved by someone else; load their version and try again";
  public static final String PROVIDER_KEY_UNSEALABLE = "The provider key cannot be encrypted";
  public static final String PROVIDER_KEY_UNREADABLE = "A stored provider key cannot be decrypted";
  public static final String CAPTION_RESERVATION_NOT_FOUND = "No reservation %s";
  public static final String CAPTION_RESERVATION_KEY_REUSED =
      "Reservation %s already stands for another call";
  public static final String CAPTION_USAGE_PERIOD_UNSUPPORTED = "days must be 7 or 30";
  public static final String CAPTION_POLICY_MISSING = "The caption source policy row is missing";

  public static final String COURSE_CODE_INVALID = "Not a course code: %s";
  public static final String COURSE_VERSION_CONFLICT = "Course %s is at version %s, not %s";

  public static final String DAILY_NEW_LIMIT_OUT_OF_RANGE = "dailyNewLimit out of range";
  public static final String DAILY_REVIEW_LIMIT_OUT_OF_RANGE = "dailyReviewLimit out of range";

  public static final String FAILURE_CODE_MISMATCH =
      "failureCode is set exactly when the request failed";

  public static final String LANGUAGE_CODE_UNSUPPORTED = "Unsupported language code";

  public static final String READY_TRANSLATION_REQUESTED =
      "A ready translation is never requested again";

  public static final String STREAK_BOUNDS_INVALID = "invalid streak bounds";

  public static final String TRANSCRIPT_VANISHED_AFTER_CONFLICT =
      "Transcript vanished after its key conflicted";
  public static final String TRANSCRIPT_VANISHED_MID_READ = "Transcript row vanished mid-read";
  public static final String TRANSCRIPT_WITHOUT_VIDEO_SOURCE = "Transcript without a video source";

  public static final String TRANSLATION_REQUEST_NOT_PENDING =
      "Only a pending translation request can be answered";
  public static final String TRANSLATION_REQUEST_VANISHED_AFTER_CONFLICT =
      "Translation request vanished after conflict";
  public static final String TRANSLATION_VANISHED_AFTER_CONFLICT =
      "Translation vanished after conflict";
  public static final String TRANSLATION_VANISHED_MID_READ = "Translation row vanished mid-read";

  public static final String VIDEO_LEARNER_VANISHED_AFTER_INSERT =
      "VideoLearner vanished after insertIfAbsent";

  public static final String VIDEO_LIBRARY_ENTRY_VANISHED_AFTER_OPEN =
      "Library entry vanished right after it was opened";
  public static final String VIDEO_TRANSCRIPT_RESULT_STALE =
      "Video transcript %s was requested again since the answered attempt";
  public static final String VIDEO_LIBRARY_ENTRY_NOT_FOUND = "Video %s is not in the library";
  public static final String VIDEO_NOTE_NOT_FOUND = "Video note %s not found";
  public static final String VIDEO_NOTE_VERSION_CONFLICT = "Video note %s is at version %s, not %s";

  public static final String YOUTUBE_VIDEO_ID_INVALID = "Not a YouTube video id";

  public static final class Fields {
    public static final String ANSWERED_AT = "answeredAt";
    public static final String AT_MS = "atMs";
    public static final String BODY = "body";
    public static final String LEARNER_ID = "learnerId";
    public static final String CODE = "code";
    public static final String CREATED_AT = "createdAt";
    public static final String DETAILS = "details";
    public static final String ENGINE = "engine";
    public static final String ID = "id";
    public static final String KIND = "kind";
    public static final String LAST_OPENED_AT = "lastOpenedAt";
    public static final String LANGUAGE = "language";
    public static final String OWNER_ID = "ownerId";
    public static final String REQUESTED_AT = "requestedAt";
    public static final String SENTENCE = "sentence";
    public static final String STATUS = "status";
    public static final String STUDY_DATE = "studyDate";
    public static final String USER_ID = "userId";
    public static final String TITLE = "title";
    public static final String TARGET_LANGUAGE = "targetLanguage";
    public static final String TIME_ZONE = "timeZone";
    public static final String UPDATED_AT = "updatedAt";
    public static final String VALUE = "value";
    public static final String VIDEO_ID = "videoId";
    public static final String VIDEO_SOURCE_ID = "videoSourceId";

    private Fields() {}
  }
}
