package io.trellis.assessment.api.error;

/** Violation codes of an invalid question, bank or exam; clients branch on them. */
public final class AssessmentViolationCodes {
  private AssessmentViolationCodes() {}

  public static final String REQUIRED = "REQUIRED";
  public static final String TOO_LONG = "TOO_LONG";
  public static final String SINGLE_LINE = "SINGLE_LINE";
  public static final String NOT_ALLOWED = "NOT_ALLOWED";
  public static final String COUNT = "COUNT";
  public static final String INVALID_ID = "INVALID_ID";
  public static final String DUPLICATE = "DUPLICATE";
  public static final String UNKNOWN_ID = "UNKNOWN_ID";
  public static final String ANSWER_KEY = "ANSWER_KEY";
  public static final String RANGE = "RANGE";
  public static final String WINDOW = "WINDOW";
}
