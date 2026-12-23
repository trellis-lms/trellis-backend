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

  public static final String FIELD_REQUIRED = "%s is required";
  public static final String FIELD_TOO_LONG = "%s must be at most %s characters";

  public static final class Fields {
    public static final String NAME = "name";
    public static final String DESCRIPTION = "description";

    private Fields() {}
  }
}
