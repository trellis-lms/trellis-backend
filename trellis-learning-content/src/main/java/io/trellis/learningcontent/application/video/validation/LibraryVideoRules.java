package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;

/** The rules every library video obeys, whether opened one at a time or imported in a batch. */
final class LibraryVideoRules {
  static final int MAX_DURATION_SECONDS = (int) (VideoLimits.MAX_TIMELINE_MS / 1_000);

  private LibraryVideoRules() {}

  static void check(
      final Violations violations,
      final String prefix,
      final String videoId,
      final String title,
      final String channelName,
      final Integer durationSeconds,
      final String language) {
    violations.check(
        YoutubeVideoId.isValid(videoId),
        prefix + "videoId",
        VideoValidationCodes.INVALID,
        "videoId is invalid");
    violations.check(
        title != null && !title.isBlank(),
        prefix + "title",
        VideoValidationCodes.REQUIRED,
        "title is required");
    violations.check(
        title == null || title.length() <= VideoLimits.MAX_TITLE,
        prefix + "title",
        VideoValidationCodes.TOO_LONG,
        "title is too long");
    violations.check(
        channelName == null || channelName.length() <= VideoLimits.MAX_CHANNEL,
        prefix + "channelName",
        VideoValidationCodes.TOO_LONG,
        "channelName is too long");
    violations.check(
        durationSeconds == null
            || (durationSeconds >= 0 && durationSeconds <= MAX_DURATION_SECONDS),
        prefix + "durationSeconds",
        VideoValidationCodes.OUT_OF_RANGE,
        "durationSeconds is out of range");
    violations.check(
        language == null || LanguageCode.isSupported(language),
        prefix + "language",
        VideoValidationCodes.UNSUPPORTED,
        "language is not a supported language tag");
  }
}
