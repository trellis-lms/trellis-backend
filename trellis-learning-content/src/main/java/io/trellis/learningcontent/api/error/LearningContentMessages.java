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
  public static final String VIDEO_TRANSCRIPT_DAILY_LIMIT =
      "No more new video transcripts today; videos already transcribed still open";
  public static final String CAPTION_POLICY_MISSING = "The caption source policy row is missing";
  public static final String VIDEO_TRANSLATION_DAILY_LIMIT =
      "No more translations for you today; translations already made still open";
  public static final String VIDEO_TRANSLATION_PLATFORM_LIMIT =
      "No more translations on this platform today; translations already made still open";
  public static final String VIDEO_TRANSLATION_TOO_LONG =
      "The transcript is longer than the %s characters that are translated";
  public static final String VIDEO_TRANSLATION_SERVER_OFF =
      "Translation by the server is switched off on this platform";
  public static final String VIDEO_WORD_MEANING_UNAVAILABLE =
      "No AI provider that can explain words is set up";
  public static final String VIDEO_WORD_MEANING_FAILED =
      "The AI provider could not explain the word; try again later";
  public static final String VIDEO_TRANSLATION_SHARING_OFF =
      "Browser translations are not shared on this platform";
  public static final String TRANSLATION_NOT_A_CHAT_PROVIDER =
      "Google Cloud Translation takes lines, not a prompt";
  public static final String TRANSLATION_PROVIDER_CONFLICT =
      "The translation providers were saved by someone else; load their version and try again";
  public static final String TRANSLATION_PROVIDER_KEY_MISSING = "No key is saved for %s";
  public static final String TRANSLATION_POLICY_MISSING =
      "The translation provider policy row is missing";

  public static final String COURSE_CODE_INVALID = "Not a course code: %s";
  public static final String COURSE_VERSION_CONFLICT = "Course %s is at version %s, not %s";

  public static final String DAILY_GOAL_MINUTES_OUT_OF_RANGE =
      "dailyGoalMinutes must be between 5 and 240";
  public static final String SENTENCE_CARDS_PER_DAY_OUT_OF_RANGE =
      "sentenceCardsPerDay out of range";

  public static final String REVIEW_BEFORE_LAST_ANSWER =
      "A card cannot be answered before its last answer";
  public static final String REVIEW_CARD_NOT_FOUND = "Review card %s not found";
  public static final String REVIEW_CARD_CHANGED = "Review card %s is at version %s, not %s";
  public static final String PRACTICE_SENTENCE_UNKNOWN =
      "No sentence the server holds matches the practised %s";
  public static final String REVIEW_CARD_SUSPENDED = "Review card %s is suspended";
  public static final String REVIEW_CARD_VERSION_CONFLICT =
      "Review card %s is at version %s, not %s";
  public static final String REVIEW_ANSWER_ID_REUSED =
      "Answer %s was already sent for another card or rating";
  public static final String REVIEW_ANSWER_NOT_FOUND = "No answer %s";
  public static final String REVIEW_UNDO_REFUSED = "Answer %s can no longer be undone";
  public static final String REVIEW_SENTENCE_KEPT =
      "Sentence card %s stays: practice would make it again";
  public static final String REVIEW_SOURCE_NOT_FOUND = "Card %s has no sentence %s";
  public static final String REVIEW_SETTINGS_VERSION_CONFLICT =
      "Review settings are at version %s, not %s";
  public static final String REVIEW_CARD_VANISHED_AFTER_INSERT =
      "Review card vanished after its key conflicted";

  public static final String FAILURE_CODE_MISMATCH =
      "failureCode is set exactly when the request failed";

  public static final String READING_REQUEST_NOT_PENDING =
      "Only a pending reading request can be answered";
  public static final String READING_VANISHED_AFTER_CONFLICT =
      "Transcript reading vanished after conflict";
  public static final String VIDEO_TRANSCRIPT_READINGS_NOT_FOUND =
      "No readings were requested for video transcript %s";
  public static final String VIDEO_TRANSCRIPT_READINGS_LANGUAGE_UNSUPPORTED =
      "Video transcript %s is in a language without readings";

  public static final String LANGUAGE_CODE_UNSUPPORTED = "Unsupported language code";

  public static final String READY_TRANSLATION_REQUESTED = "A ready translation is never retried";
  public static final String TRANSLATION_REQUEST_NOT_READY =
      "Only a ready translation request can be reopened";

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

  public static final String VIDEO_LESSON_NOT_FOUND = "Video lesson %s not found";
  public static final String VIDEO_LESSON_VERSION_CONFLICT =
      "Video lesson %s was changed elsewhere since version %s";
  public static final String VIDEO_LESSON_OWNER_REQUIRED =
      "A signed-in user account is required to make video lessons";
  public static final String VIDEO_ASSIGNMENT_NOT_FOUND = "Video assignment %s not found";
  public static final String VIDEO_ASSIGNMENT_CLASS_NOT_FOUND = "Class %s not found";
  public static final String VIDEO_ASSIGNMENT_CLASS_ARCHIVED = "Class %s is archived";
  public static final String VIDEO_ASSIGNMENT_NOT_SAVED = "Video lesson %s has not been saved yet";
  public static final String VIDEO_ASSIGNMENT_EMBED_REFUSED =
      "The video of lesson %s cannot be played outside YouTube";
  public static final String VIDEO_ASSIGNMENT_NOT_OPEN = "Video assignment %s opens at %s";
  public static final String VIDEO_ASSIGNMENT_CANCELLED = "Video assignment %s was cancelled";
  public static final String VIDEO_ASSIGNMENT_CHANGED =
      "Video assignment %s was changed elsewhere; read it again";
  public static final String VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED = "Step %s was not assigned";
  public static final String VIDEO_ASSIGNMENT_SENTENCE_NOT_FOUND = "Sentence %s not found";
  public static final String VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND = "Student %s not found";
  public static final String VIDEO_ASSIGNMENT_WORD_NOT_FOUND = "Word %s not found";
  public static final String VIDEO_ASSIGNMENT_ALL_FINISHED =
      "Every student of video assignment %s has finished";
  public static final String VIDEO_ASSIGNMENT_STUDENT_FINISHED = "Student %s has finished";
  public static final String VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND = "Exam round %s not found";
  public static final String VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE =
      "Exam round %s is not for these classes or takes no more work";
  public static final String VIDEO_ASSIGNMENT_CLASSES_ARCHIVED =
      "Every class of video assignment %s is archived";
  public static final String VIDEO_ASSIGNMENT_ALREADY_GIVEN = "%s already has this lesson until %s";

  public static final class Fields {
    public static final String ANSWERED_AT = "answeredAt";
    public static final String AT_MS = "atMs";
    public static final String BODY = "body";
    public static final String LEARNER_ID = "learnerId";
    public static final String CODE = "code";
    public static final String CREATED_AT = "createdAt";
    public static final String DUE_AT = "dueAt";
    public static final String CARD_TYPE = "cardType";
    public static final String CARD_KEY = "cardKey";
    public static final String DECK_KIND = "deckKind";
    public static final String SCHEDULE = "schedule";
    public static final String STATE = "state";
    public static final String SURFACE = "surface";
    public static final String MEANING = "meaning";
    public static final String NOTE = "note";
    public static final String TOPIC_CHOICE = "topicChoice";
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
    public static final String OUTCOME = "outcome";
    public static final String CONTEXT = "context";
    public static final String SENTENCE_KEY = "sentenceKey";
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
