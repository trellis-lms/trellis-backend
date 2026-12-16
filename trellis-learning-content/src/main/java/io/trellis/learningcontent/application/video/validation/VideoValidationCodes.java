package io.trellis.learningcontent.application.video.validation;

/** The violation codes every video validator reports, so a client reads one vocabulary. */
final class VideoValidationCodes {
  static final String REQUIRED = "REQUIRED";
  static final String INVALID = "INVALID";
  static final String UNSUPPORTED = "UNSUPPORTED";
  static final String TOO_LONG = "TOO_LONG";
  static final String TOO_MANY = "TOO_MANY";
  static final String OUT_OF_RANGE = "OUT_OF_RANGE";
  static final String NOT_ALLOWED = "NOT_ALLOWED";
  static final String OUT_OF_ORDER = "OUT_OF_ORDER";
  static final String UNANSWERED = "UNANSWERED";

  private VideoValidationCodes() {}
}
