package io.trellis.assessment.api.error;

/** Exception, precondition and validation messages of trellis-assessment. */
public final class AssessmentMessages {
  private AssessmentMessages() {}

  public static final String ITEM_SET_NOT_FOUND = "Item set %s not found";
  public static final String ITEM_NOT_FOUND = "Item %s not found in item set %s";
  public static final String ITEM_SET_VERSION_CONFLICT = "Item set %s is at version %s, not %s";
  public static final String ITEM_VERSION_CONFLICT = "Item %s is at version %s, not %s";
  public static final String ITEM_SET_FULL = "Item set %s already holds %s items";
  public static final String ITEM_SET_OWNER_REQUIRED =
      "Only a signed-in account can own an item set";

  public static final String ITEM_KIND_MISMATCH =
      "The content and the answer key must belong to the item type";
  public static final String ITEM_SET_VANISHED_AFTER_WRITE =
      "Item set vanished after it was written";
  public static final String ITEM_CONTENT_UNREADABLE = "Stored item content cannot be read";
  public static final String ITEM_CONTENT_UNWRITABLE = "Item content cannot be written";

  public static final String FIELD_REQUIRED = "%s is required";
  public static final String FIELD_TOO_LONG = "%s must be at most %s characters";
  public static final String FIELD_SINGLE_LINE = "%s must be a single line";
  public static final String FIELD_NOT_ALLOWED = "%s does not belong to this item type";
  public static final String FIELD_COUNT_OUT_OF_RANGE = "%s must hold between %s and %s entries";
  public static final String ID_INVALID =
      "%s must be 1 to 32 letters, digits, hyphens or underscores";
  public static final String ID_DUPLICATE = "%s repeats an id used before";
  public static final String ID_UNKNOWN = "%s names an id the content does not have";
  public static final String CORRECT_ANSWER_REQUIRED = "%s must name at least one correct answer";
  public static final String SINGLE_CORRECT_REQUIRED = "%s must name exactly one correct answer";
  public static final String ANSWER_DUPLICATE = "%s repeats an answer once normalized";
  public static final String BLANK_MARKERS_MISMATCH =
      "The blanks of %s and the markers of the text must name the same ids";
  public static final String BLANK_MARKER_MISSING = "%s needs at least one {{id}} marker";
  public static final String PAIR_NOT_MATCHED_ONCE =
      "Every left and right entry must be matched exactly once";
  public static final String VIDEO_ID_INVALID = "%s must be an 11-character video id";
  public static final String MEDIA_RANGE_INVALID =
      "%s must start at 0 or later and end after it starts";
  public static final String ORDER_MISMATCH = "%s must list every item of the set exactly once";
  public static final String ID_NOT_CANONICAL = "%s must be a decimal id";

  public static final class Fields {
    public static final String ACCEPTED_ANSWERS = "acceptedAnswers";
    public static final String ANSWER_KEY = "answerKey";
    public static final String BLANKS = "blanks";
    public static final String CLOZE_TEXT = "clozeText";
    public static final String CONTENT = "content";
    public static final String STATEMENT_IS_TRUE = "statementIsTrue";
    public static final String CORRECT_OPTION_IDS = "correctOptionIds";
    public static final String CREATED_AT = "createdAt";
    public static final String DESCRIPTION = "description";
    public static final String DETAILS = "details";
    public static final String EXPLANATION = "explanation";
    public static final String ID = "id";
    public static final String ITEM_IDS = "itemIds";
    public static final String ITEM_SET_ID = "itemSetId";
    public static final String LEFT_ENTRIES = "leftEntries";
    public static final String LEFT_ENTRY_ID = "leftEntryId";
    public static final String MATCHES = "matches";
    public static final String MEDIA_ANCHOR = "mediaAnchor";
    public static final String MEDIA_ANCHOR_END_MS = "mediaAnchor.endMs";
    public static final String MEDIA_ANCHOR_START_MS = "mediaAnchor.startMs";
    public static final String MEDIA_ANCHOR_VIDEO_ID = "mediaAnchor.videoId";
    public static final String OPTIONS = "options";
    public static final String OWNER_ID = "ownerId";
    public static final String POSITION = "position";
    public static final String PROMPT = "prompt";
    public static final String RIGHT_ENTRY_ID = "rightEntryId";
    public static final String RIGHT_ENTRIES = "rightEntries";
    public static final String TAG = "tag";
    public static final String TEXT = "text";
    public static final String TITLE = "title";
    public static final String TYPE = "type";

    private Fields() {}
  }
}
