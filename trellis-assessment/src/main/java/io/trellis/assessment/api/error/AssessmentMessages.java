package io.trellis.assessment.api.error;

/** Exception, precondition and validation messages of trellis-assessment. */
public final class AssessmentMessages {
  private AssessmentMessages() {}

  public static final String QUESTION_BANK_NOT_FOUND = "Question bank %s not found";
  public static final String QUESTION_NOT_FOUND = "Question %s not found";
  public static final String QUESTION_SET_NOT_FOUND = "Exam %s not found";
  public static final String QUESTION_SET_REVISION_NOT_FOUND = "Revision %s of exam %s not found";
  public static final String QUESTION_SET_SHARE_REFUSED =
      "The exam cannot be shared with this address";
  public static final String QUESTION_SET_SHARE_LIMIT =
      "An exam can be shared with at most %s people";
  public static final String QUESTION_SET_SHARE_NOT_FOUND = "Share not found";
  public static final String POINTS_INVALID =
      "%s must be between 0.01 and 100 with at most two decimal places";
  public static final String ITEM_NEEDS_QUESTION = "%s needs a question revision or a question";
  public static final String QUESTION_REPEATED = "%s repeats a question of this exam";
  public static final String RUBRIC_REQUIRED = "%s is required when the exam has an essay";
  public static final String TOO_MANY_PICTURES =
      "The exam shows %s pictures; an exam may show at most %s";
  public static final String NOTHING_TO_COPY = "Every chosen question is already in this exam";
  public static final String QUESTION_BANK_ARCHIVED = "Question bank %s is archived";
  public static final String VERSION_CONFLICT = "%s is at version %s, not %s";
  public static final String OWNER_REQUIRED = "Only a signed-in account can own this content";
  public static final String DOCUMENT_UNREADABLE = "Stored question content cannot be read";
  public static final String DOCUMENT_UNWRITABLE = "Question content cannot be written";
  public static final String ANSWER_KEY_UNKNOWN = "Answer key %s is not configured";
  public static final String ANSWER_KEY_UNSEALABLE = "The answer key cannot be encrypted";
  public static final String ANSWER_KEY_UNREADABLE = "A stored answer key cannot be decrypted";
  public static final String DEFAULT_BANK_MISSING = "The default question bank was not created";

  public static final String PRACTICE_SET_NOT_FOUND = "Practice set %s not found";
  public static final String PRACTICE_QUESTION_NOT_FOUND = "Question %s is not in this set";
  public static final String MISTAKE_NOT_FOUND = "Mistake %s was not found";
  public static final String REVIEW_GAME_NOT_FOUND = "No review game for round %s";
  public static final String REVIEW_GAME_QUESTION_NOT_FOUND =
      "The review game does not ask question %s";
  public static final String MISTAKE_RETRY_CONFLICT = "Retry %s was already recorded differently";
  public static final String MOCK_EXAM_NOT_FOUND = "Mock exam %s not found";
  public static final String MOCK_EXAM_CLOSED = "Mock exam %s is over";
  public static final String MOCK_EXAM_CONFLICT = "Attempt %s was already started differently";
  public static final String MOCK_EXAM_EMPTY = "The set has no question these settings can ask";
  public static final String ANSWER_FOREIGN = "An answer names a question or choice the exam lacks";
  public static final String PRACTICE_RUN_CONFLICT = "Run %s was already recorded differently";
  public static final String FIELD_UNREADABLE = "%s holds a character that cannot be stored";
  public static final String FIELD_OUT_OF_RANGE = "%s is out of range";
  public static final String FLASHCARD_VERDICT_REQUIRED =
      "%s must each hold isKnown in a flashcard run";
  public static final String RUN_TOO_OLD = "%s is more than %s days ago";
  public static final String FIELD_REQUIRED = "%s is required";
  public static final String FIELD_TOO_LONG = "%s must be at most %s characters";
  public static final String FIELD_SINGLE_LINE = "%s must be a single line";
  public static final String FIELD_NOT_ALLOWED = "%s does not belong to this question type";
  public static final String FIELD_COUNT_OUT_OF_RANGE = "%s must hold between %s and %s entries";
  public static final String ID_INVALID =
      "%s must be 1 to 32 letters, digits, hyphens or underscores";
  public static final String ID_DUPLICATE = "%s repeats an id used before";
  public static final String ID_UNKNOWN = "%s names an id the content does not have";
  public static final String TEXT_DUPLICATE = "%s repeats an entry";
  public static final String SINGLE_CORRECT_REQUIRED = "%s must name exactly one correct answer";
  public static final String CORRECT_ANSWER_REQUIRED = "%s must name at least one correct answer";
  public static final String STATEMENTS_MISMATCH = "%s must answer every statement exactly once";
  public static final String PAIRS_MISMATCH =
      "%s must match every left and right entry exactly once";
  public static final String ORDER_MISMATCH = "%s must list every item exactly once";

  public static final String EXAM_ROUND_NOT_FOUND = "Exam round %s not found";
  public static final String EXAM_LINK_NOT_FOUND = "No exam has this link";
  public static final String EXAM_GUEST_LIMIT_REACHED = "This exam takes no more guests";
  public static final String GUEST_NAME_INVALID = "%s must be one line of 1 to %s characters";
  public static final String GUEST_EMAIL_INVALID =
      "%s must be an email address of at most %s characters";
  public static final String LINK_CODE_EXHAUSTED = "No free link code was found in %s tries";
  public static final String ROUND_CLASS_NOT_FOUND = "Class %s not found";
  public static final String ROUND_CLASS_ARCHIVED = "Class %s is archived";
  public static final String ROUND_NO_AUDIENCE =
      "The link is the only way into this round: keep it on, or give the round to a class";
  public static final String ROUND_WITHOUT_STUDENTS = "The chosen classes have no student";
  public static final String ROUND_STUDENT_UNKNOWN =
      "Every chosen student must be an active member of one of your classes";
  public static final String ROUND_STATE = "Exam round %s is %s";
  public static final String ROUND_ATTEMPTS_RUNNING = "Exam round %s has %s students taking it";
  public static final String ROUND_PARTICIPANT_NOT_FOUND = "Student %s is not in the round";
  public static final String ROUND_PARTICIPANT_STATE = "Not possible for student %s now";
  public static final String ROUND_GUEST_NOT_FOUND = "Guest %s is not in the round";
  public static final String ROUND_GUEST_STATE = "Not possible for guest %s now";
  public static final String GUEST_DETAILS_CLEARED = "The guest's details were cleared";
  public static final String GUEST_ATTEMPT_RUNNING = "Guest %s has an attempt running";
  public static final String REMINDER_NOBODY = "Nobody is left to remind";
  public static final String REMINDER_GUESTS = "Reminders are never sent to guests";
  public static final String SEAT_ONE_ID = "%s takes a studentId or a guestId, not both";
  public static final String ALIAS_LENGTH = "alias must hold 1 to %s characters";
  public static final String ALIAS_TAKEN = "Another student of the round has this alias";
  public static final String REMINDER_TEXT = "text must hold 1 to %s characters";
  public static final String ROUND_LOCKED = "Part of exam round %s can no longer be changed";
  public static final String REASON_REQUIRED = "A reason of at most %s characters is required";
  public static final String WINDOW_HALF = "Give both the opening and the closing time, or neither";
  public static final String WINDOW_ORDER = "Closing must be after opening";
  public static final String DUE_OUTSIDE_WINDOW =
      "The due date needs a closing time and must lie between opening and closing";
  public static final String WINDOW_PASSED = "The closing time has passed";
  public static final String NUMBER_OUT_OF_RANGE = "%s must be between %s and %s";
  public static final String THRESHOLD_OUT_OF_RANGE =
      "%s must be between 0 and the exam's points with at most two decimal places";
  public static final String DOCUMENT_NOT_ALLOWED = "%s must be a text document without files";

  public static final String RELEASE_REFUSED = "Nothing was released";
  public static final String ROUND_PAPERS_WAITING =
      "Exam round %s has %s papers to mark and %s to release";
  public static final String GRADE_STALE = "The paper has changed since it was read";
  public static final String GRADE_QUESTION_NOT_MARKABLE = "%s is not scored by hand";
  public static final String GRADE_POINTS =
      "%s must be between 0 and the question's points with at most two decimal places";

  public static final String ATTEMPT_NOT_FOUND = "Attempt %s not found";
  public static final String ATTEMPT_NOT_ALLOWED = "You may not take exam round %s";
  public static final String ATTEMPT_LIMIT_REACHED = "No attempt is left for exam round %s";
  public static final String ATTEMPT_WINDOW_OVER = "The time for exam round %s has passed";

  public static final String ATTEMPT_LINK_CLOSED =
      "The link of exam round %s is off for new attempts";
  public static final String ATTEMPT_BLOCKED = "Attempt %s is blocked by the teacher";
  public static final String ATTEMPT_OVER = "Attempt %s is handed in";
  public static final String ATTEMPT_DEVICE_MISMATCH =
      "Attempt %s is being taken on another device or sign-in";
  public static final String DEVICE_IN_USE = "Another exam is running on this device";
  public static final String ATTEMPT_NOT_BOUND = "Attempt %s is not tied to a device";
  public static final String DEVICE_PEPPER_TOO_SHORT =
      "trellis.assessment.exam-device.pepper needs at least %s characters";
  public static final String ATTEMPT_ITEMS = "%s must hold 1 to %s entries";
  public static final String ATTEMPT_ENTRY_REPEATED = "%s repeats a question";
  public static final String ATTEMPT_QUESTION_UNKNOWN = "%s is not a question of this paper";
  public static final String ATTEMPT_RESPONSE_INVALID = "%s does not fit the question's type";

  public static final String ATTEMPT_LEAVE_INCOMPLETE =
      "%s needs a kind, a leftAt and a clientEventId of at most %s characters";

  public static final String GRADEBOOK_SCORE_RANGE =
      "Scores are from 0 to 10, and the lowest is not above the highest";
  public static final String GRADEBOOK_TIME_RANGE = "The hand-in time is not a real date";
  public static final String DEVICE_MONITOR_TIME_RANGE = "The event time is not a real date";
  public static final String GRADEBOOK_EXPORT_TOO_LARGE =
      "A download holds at most %s rows; narrow the filters";

  public static final String LIVE_CHALLENGE_NOT_FOUND = "Live challenge %s not found";
  public static final String LIVE_CHALLENGE_NO_QUESTION =
      "The exam has no single choice, multiple choice or true/false question";
  public static final String LIVE_CHALLENGE_CLASS_BUSY =
      "Class %s already has a live challenge that has not ended";
  public static final String LIVE_CHALLENGE_EXAM_IN_USE =
      "Exam %s is in a scheduled or open round; confirm to show its answers to this class";
  public static final String LIVE_CHALLENGE_FULL = "Live challenge %s already has %d players";
  public static final String LIVE_CHALLENGE_OVER = "Live challenge %s has ended";
  public static final String LIVE_CHALLENGE_TAKEN_OVER = "Live challenge %s changed elsewhere";
  public static final String LIVE_TICKET_HASH_UNAVAILABLE = "Tickets cannot be hashed";

  public static final String TAKER_ONE_ID = "A seat is a student's or a guest's, exactly one";

  public static final class Fields {
    public static final String GUEST_NAME = "name";
    public static final String GUEST_EMAIL = "email";
    public static final String SECONDS_PER_QUESTION = "settings.secondsPerQuestion";
    public static final String MIN_SCORE = "minScore";
    public static final String FROM = "from";
    public static final String HANDED_IN_FROM = "handedInFrom";
    public static final String LEAVES = "leaves";
    public static final String ITEMS_SCORED = "items";
    public static final String POINTS = "points";
    public static final String FEEDBACK = "feedback";
    public static final String GRADE_NUMBER = "gradeNumber";
    public static final String PAPERS = "papers";
    public static final String STUDENT_ID = "studentId";
    public static final String ATTEMPT_ID = "attemptId";
    public static final String ANSWERS = "answers";
    public static final String QUESTION_REVISION_ID = "questionRevisionId";
    public static final String RESPONSE = "response";
    public static final String BASE_VERSION = "baseVersion";
    public static final String AUDIENCE = "audience";
    public static final String CLASS_IDS = "classIds";
    public static final String STUDENT_IDS = "studentIds";
    public static final String GUEST_ID = "guestId";
    public static final String GUEST_IDS = "guestIds";
    public static final String MODE = "mode";
    public static final String OPENS_AT = "opensAt";
    public static final String CLOSES_AT = "closesAt";
    public static final String DUE_AT = "dueAt";
    public static final String LATE_POLICY = "latePolicy";
    public static final String DURATION_MINUTES = "durationMinutes";
    public static final String MAX_ATTEMPTS = "maxAttempts";
    public static final String LEAVE_LIMIT = "leaveLimit";
    public static final String REQUIRE_FULL_SCREEN = "requireFullScreen";
    public static final String STATEMENT_SCORING = "statementScoring";
    public static final String THRESHOLD = "threshold";
    public static final String INSTRUCTIONS = "instructions";
    public static final String NOTICE = "notice";
    public static final String PAPER_HEADER = "paperHeader";
    public static final String REASON = "reason";
    public static final String ALIAS = "alias";
    public static final String TEXT = "text";

    public static final String NAME = "name";
    public static final String SUBJECT = "subject";
    public static final String TOPIC = "topic";
    public static final String LANGUAGE = "language";
    public static final String TYPE = "type";
    public static final String PROMPT = "prompt";
    public static final String EXPLANATION = "explanation";
    public static final String OPTIONS = "content.options";
    public static final String STATEMENTS = "content.statements";
    public static final String LEFT_ENTRIES = "content.leftEntries";
    public static final String RIGHT_ENTRIES = "content.rightEntries";
    public static final String ITEMS = "content.items";
    public static final String CORRECT_OPTION_IDS = "answerKey.correctOptionIds";
    public static final String CORRECT = "answerKey.correct";
    public static final String STATEMENT_ANSWERS = "answerKey.statementAnswers";
    public static final String ACCEPTED_ANSWERS = "answerKey.acceptedAnswers";
    public static final String PAIRS = "answerKey.pairs";
    public static final String ORDER = "answerKey.order";
    public static final String ID = "id";
    public static final String TITLE = "title";
    public static final String DESCRIPTION = "description";
    public static final String ESSAY_RUBRIC_LABEL = "essayRubricLabel";
    public static final String SECTIONS = "sections";
    public static final String PICTURES = "pictures";
    public static final String QUESTION_REVISION_IDS = "questionRevisionIds";
    public static final String QUESTIONS = "questions";
    public static final String OWNER_ID = "ownerId";
    public static final String CLIENT_RUN_ID = "clientRunId";
    public static final String CLIENT_ATTEMPT_ID = "clientAttemptId";
    public static final String QUESTION_COUNT = "questionCount";
    public static final String TIME_LIMIT = "timeLimitMinutes";
    public static final String SCORE = "score";
    public static final String OUTCOMES = "outcomes";
    public static final String PRACTISED_AT = "practisedAt";

    private Fields() {}
  }
}
