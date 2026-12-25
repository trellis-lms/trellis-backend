package io.trellis.classroom.api.error;

/** Exception, precondition and validation messages of trellis-classroom. */
public final class ClassroomMessages {
  private ClassroomMessages() {}

  public static final String CLASS_NOT_FOUND = "Class %s not found";
  public static final String INVITE_NOT_FOUND = "This code cannot be used";
  public static final String MEMBER_NOT_FOUND = "Student %s is not in class %s";
  public static final String INVITE_NOT_PENDING = "Invite %s of class %s is no longer pending";
  public static final String CLASS_ARCHIVED = "Class %s is archived";
  public static final String CLASS_NOT_ARCHIVED = "Class %s is not archived";
  public static final String ARCHIVE_BLOCKED = "Class %s still has %s open item(s)";
  public static final String VERSION_CONFLICT = "Class %s is at version %s, not %s";
  public static final String ACCOUNT_REQUIRED = "Only a signed-in account can do this";
  public static final String INVITE_CODE_EXHAUSTED = "No free invite code was found in %s tries";
  public static final String INVITE_CODE_INVALID = "An invite code is %s of %s";

  public static final String POST_NOT_FOUND = "Post %s not found";
  public static final String POST_ALREADY_PUBLISHED = "Post %s is already published";
  public static final String POST_NOT_PUBLISHED = "Post %s is not published";
  public static final String POST_PIN_LIMIT = "Class %s already has %s pinned posts";
  public static final String POST_VERSION_CONFLICT = "Post %s is at version %s, not %s";

  public static final String TOO_MANY_CLASSES = "At most %s classes at once";
  public static final String FIELD_HAS_CONTROL_CHARACTER = "%s must not hold control characters";
  public static final String FIELD_REQUIRED = "%s is required";
  public static final String FIELD_TOO_LONG = "%s must be at most %s characters";

  public static final class Fields {
    public static final String NAME = "name";
    public static final String CLASS_IDS = "classIds";
    public static final String TITLE = "title";
    public static final String BODY = "body";
    public static final String DESCRIPTION = "description";

    private Fields() {}
  }
}
