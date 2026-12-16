package io.trellis.assessment.api.error;

/** Stable codes of the field errors in a 400 response; clients translate them. */
public final class AssessmentViolationCodes {
  public static final String REQUIRED = "REQUIRED";
  public static final String TOO_LONG = "TOO_LONG";
  public static final String CONTROL_CHARACTERS = "CONTROL_CHARACTERS";

  /** The member belongs to another item type than the one the item declares. */
  public static final String NOT_ALLOWED = "NOT_ALLOWED";

  public static final String COUNT_OUT_OF_RANGE = "COUNT_OUT_OF_RANGE";
  public static final String INVALID_ID = "INVALID_ID";
  public static final String DUPLICATE_ID = "DUPLICATE_ID";

  /** An answer key names an option, blank or side that the content does not have. */
  public static final String UNKNOWN_ID = "UNKNOWN_ID";

  /** An item without a correct answer cannot be graded. */
  public static final String CORRECT_ANSWER_REQUIRED = "CORRECT_ANSWER_REQUIRED";

  public static final String SINGLE_CORRECT_REQUIRED = "SINGLE_CORRECT_REQUIRED";
  public static final String DUPLICATE_ANSWER = "DUPLICATE_ANSWER";
  public static final String BLANK_MARKER_MISMATCH = "BLANK_MARKER_MISMATCH";
  public static final String PAIR_NOT_MATCHED_ONCE = "PAIR_NOT_MATCHED_ONCE";
  public static final String INVALID_VIDEO_ID = "INVALID_VIDEO_ID";
  public static final String INVALID_RANGE = "INVALID_RANGE";

  /** The submitted order is not exactly the items the set holds. */
  public static final String ORDER_MISMATCH = "ORDER_MISMATCH";

  private AssessmentViolationCodes() {}
}
