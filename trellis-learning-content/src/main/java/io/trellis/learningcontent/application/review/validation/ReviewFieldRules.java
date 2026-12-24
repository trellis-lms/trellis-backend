package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;

/** The field checks the review validators share, so every save reports them alike. */
final class ReviewFieldRules {
  private ReviewFieldRules() {}

  static void requiredText(
      final Violations violations, final String field, final String value, final int max) {
    if (value == null || value.isBlank()) {
      violations.add(field, VideoValidationCodes.REQUIRED, field + " is required");
      return;
    }
    optionalText(violations, field, value, max);
  }

  static void optionalText(
      final Violations violations, final String field, final String value, final int max) {
    violations.check(
        value == null || value.length() <= max,
        field,
        VideoValidationCodes.TOO_LONG,
        field + " must be at most " + max + " characters");
  }

  static void language(final Violations violations, final String field, final String value) {
    violations.check(
        value != null && LanguageCode.isSupported(value),
        field,
        VideoValidationCodes.UNSUPPORTED,
        field + " must be a supported language code");
  }

  static void segment(
      final Violations violations,
      final String prefix,
      final String videoId,
      final Long startMs,
      final Long endMs) {
    violations.check(
        videoId != null && YoutubeVideoId.isValid(videoId),
        prefix + "videoId",
        VideoValidationCodes.INVALID,
        "videoId must be an 11-character YouTube id");
    violations.check(
        startMs != null && startMs >= 0,
        prefix + "startMs",
        VideoValidationCodes.OUT_OF_RANGE,
        "startMs must not be negative");
    violations.check(
        startMs == null || endMs != null && endMs > startMs,
        prefix + "endMs",
        VideoValidationCodes.OUT_OF_ORDER,
        "endMs must be after startMs");
  }
}
