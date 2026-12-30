package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.domain.video.value.VideoLimits;

/** Catches a half-copied key; the provider alone decides whether a key works. */
final class ProviderKeyShape {
  private ProviderKeyShape() {}

  static void check(final String key, final Violations violations) {
    violations.check(
        key != null
            && key.length() >= VideoLimits.MIN_PROVIDER_KEY
            && key.length() <= VideoLimits.MAX_PROVIDER_KEY
            && key.chars().noneMatch(Character::isWhitespace),
        "key",
        VideoValidationCodes.INVALID,
        "key must be 16 to 200 characters without spaces");
  }
}
