package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.validation.Violations;
import java.util.regex.Pattern;

/** A model name goes into a provider's URL and request, so it is a plain identifier. */
final class TranslationModelName {
  private static final Pattern NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,99}");

  private TranslationModelName() {}

  static void check(final String model, final Violations violations) {
    violations.check(
        model != null && NAME.matcher(model).matches(),
        "model",
        VideoValidationCodes.INVALID,
        "model must be 1 to 100 letters, digits, dots, dashes or underscores");
  }
}
