package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A BCP-47 language tag from a closed list. Requests are keyed by the exact tag, so accepting
 * arbitrary case or spelling would let one video fan out into many transcript rows (and many
 * upstream fetches) for the same language.
 *
 * <p>A new request names a language of the list ({@link #isSupported}). A video's own captions can
 * be in one that nobody can ask for; {@link #ofCaptions} names those by their base language, and
 * whatever a learner keeps from them carries that name ({@link #isKept}).
 */
public record LanguageCode(String value) {
  private static final Pattern BASE = Pattern.compile("^[a-z]{2,3}$");

  private static final Pattern TRADITIONAL_CHINESE =
      Pattern.compile("^zh-(Hant|TW|HK|MO)(-.*)?$", Pattern.CASE_INSENSITIVE);
  private static final Set<String> SUPPORTED =
      Set.of(
          "ar", "bn", "cs", "de", "el", "en", "en-GB", "en-US", "es", "es-419", "es-ES", "fa", "fi",
          "fr", "he", "hi", "hu", "id", "it", "ja", "ko", "ms", "nl", "pl", "pt", "pt-BR", "pt-PT",
          "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh", "zh-CN", "zh-Hans", "zh-Hant", "zh-TW");

  public LanguageCode {
    Checks.notNull(value, LearningContentMessages.Fields.VALUE);
    if (!isKept(value)) {
      throw new IllegalArgumentException(LearningContentMessages.LANGUAGE_CODE_UNSUPPORTED);
    }
  }

  /** For an optional language: null stays null instead of failing the non-null check. */
  public static LanguageCode ofNullable(final String value) {
    return value == null ? null : new LanguageCode(value);
  }

  /**
   * The language under which a video's captions are kept, whatever region or script their tag adds:
   * the base language, and {@code zh-TW} for traditional Chinese. Empty when the tag names no
   * language.
   */
  public static Optional<LanguageCode> ofCaptions(final String tag) {
    return SpokenLanguage.of(tag)
        .map(
            spoken ->
                new LanguageCode(
                    TRADITIONAL_CHINESE.matcher(tag).matches() ? "zh-TW" : spoken.value()));
  }

  /**
   * Whether captions tagged {@code tag} are in another language than this one. Regions and scripts
   * of one language are not another language; a tag that names none is not either.
   */
  public boolean isAnotherLanguageThan(final String tag) {
    return SpokenLanguage.of(tag)
        .map(spoken -> !spoken.equals(SpokenLanguage.of(value).orElseThrow()))
        .orElse(false);
  }

  /** A language a video can be asked for in. */
  public static boolean isSupported(final String candidate) {
    return candidate != null && SUPPORTED.contains(candidate);
  }

  /** A language captions, and what is saved from them, can be in. */
  public static boolean isKept(final String candidate) {
    return isSupported(candidate) || (candidate != null && BASE.matcher(candidate).matches());
  }
}
