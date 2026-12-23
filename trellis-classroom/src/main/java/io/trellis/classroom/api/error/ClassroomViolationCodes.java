package io.trellis.classroom.api.error;

/** Violation codes of invalid class details; clients branch on them. */
public final class ClassroomViolationCodes {
  private ClassroomViolationCodes() {}

  public static final String REQUIRED = "REQUIRED";
  public static final String TOO_LONG = "TOO_LONG";
}
