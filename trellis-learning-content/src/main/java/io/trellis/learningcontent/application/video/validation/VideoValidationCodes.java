package io.trellis.learningcontent.application.video.validation;

/** The violation codes every video validator reports, so a client reads one vocabulary. */
public final class VideoValidationCodes {
  public static final String REQUIRED = "REQUIRED";
  public static final String INVALID = "INVALID";
  public static final String UNSUPPORTED = "UNSUPPORTED";
  public static final String TOO_LONG = "TOO_LONG";
  public static final String TOO_MANY = "TOO_MANY";
  public static final String OUT_OF_RANGE = "OUT_OF_RANGE";
  public static final String NOT_ALLOWED = "NOT_ALLOWED";
  public static final String OUT_OF_ORDER = "OUT_OF_ORDER";
  public static final String UNANSWERED = "UNANSWERED";
  public static final String MISMATCH = "MISMATCH";

  private VideoValidationCodes() {}
}
