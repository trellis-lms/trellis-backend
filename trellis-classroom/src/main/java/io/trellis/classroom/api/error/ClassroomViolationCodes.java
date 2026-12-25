package io.trellis.classroom.api.error;

/** Violation codes of invalid class details and posts; clients branch on them. */
public final class ClassroomViolationCodes {
  private ClassroomViolationCodes() {}

  public static final String REQUIRED = "REQUIRED";
  public static final String TOO_LONG = "TOO_LONG";
  public static final String TOO_MANY = "TOO_MANY";
  public static final String INVALID_CHARACTER = "INVALID_CHARACTER";
}
