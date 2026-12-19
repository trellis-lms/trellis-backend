package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.util.Set;

/**
 * A BCP-47 language tag from a closed list. Requests are keyed by the exact tag, so accepting
 * arbitrary case or spelling would let one video fan out into many transcript rows (and many
 * upstream fetches) for the same language.
 */
public record LanguageCode(String value) {
  private static final Set<String> SUPPORTED =
      Set.of(
          "ar", "bn", "cs", "de", "el", "en", "en-GB", "en-US", "es", "es-419", "es-ES", "fa", "fi",
          "fr", "he", "hi", "hu", "id", "it", "ja", "ko", "ms", "nl", "pl", "pt", "pt-BR", "pt-PT",
          "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh", "zh-CN", "zh-Hans", "zh-Hant", "zh-TW");

  public LanguageCode {
    Checks.notNull(value, LearningContentMessages.Fields.VALUE);
    if (!isSupported(value)) {
      throw new IllegalArgumentException(LearningContentMessages.LANGUAGE_CODE_UNSUPPORTED);
    }
  }

  /** For an optional language: null stays null instead of failing the non-null check. */
  public static LanguageCode ofNullable(final String value) {
    return value == null ? null : new LanguageCode(value);
  }

  public static boolean isSupported(final String candidate) {
    return candidate != null && SUPPORTED.contains(candidate);
  }
}
