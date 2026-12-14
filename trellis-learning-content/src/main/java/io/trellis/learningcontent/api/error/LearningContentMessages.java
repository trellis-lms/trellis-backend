package io.trellis.learningcontent.api.error;

/** Exception and precondition messages of trellis-learning-content. */
public final class LearningContentMessages {
  private LearningContentMessages() {}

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

  public static final String YOUTUBE_VIDEO_ID_INVALID = "Not a YouTube video id";

  public static final class Fields {
    public static final String ANSWERED_AT = "answeredAt";
    public static final String CODE = "code";
    public static final String CREATED_AT = "createdAt";
    public static final String DETAILS = "details";
    public static final String ENGINE = "engine";
    public static final String ID = "id";
    public static final String KIND = "kind";
    public static final String LANGUAGE = "language";
    public static final String OWNER_ID = "ownerId";
    public static final String REQUESTED_AT = "requestedAt";
    public static final String SENTENCE = "sentence";
    public static final String STATUS = "status";
    public static final String STUDY_DATE = "studyDate";
    public static final String SUBJECT = "subject";
    public static final String TARGET_LANGUAGE = "targetLanguage";
    public static final String TIME_ZONE = "timeZone";
    public static final String UPDATED_AT = "updatedAt";
    public static final String VALUE = "value";
    public static final String VIDEO_ID = "videoId";
    public static final String VIDEO_SOURCE_ID = "videoSourceId";

    private Fields() {}
  }
}
