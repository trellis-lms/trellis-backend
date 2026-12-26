package io.trellis.learningcontent.domain.video.value;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The language spoken in a video, as a base language subtag: regions and scripts are folded, so
 * {@code en-GB} and {@code en-US} are one group, as are {@code zh-Hans} and {@code zh-Hant}. Not a
 * closed list like {@link LanguageCode}: a video can be in a language nobody can request.
 */
public record SpokenLanguage(String value) {
  /** A BCP 47 tag whose primary subtag is a language. */
  public static final String TAG_PATTERN = "^[A-Za-z]{2,3}(-[A-Za-z0-9]{1,8})*$";

  private static final Pattern TAG = Pattern.compile(TAG_PATTERN);
  private static final Pattern BASE = Pattern.compile("^[a-z]{2,3}$");

  /** ISO 639-2 codes that name no one language. */
  private static final Set<String> NO_LANGUAGE = Set.of("mis", "mul", "und", "zxx");

  /** Withdrawn codes that YouTube still sends. */
  private static final Map<String, String> RENAMED = Map.of("in", "id", "iw", "he", "ji", "yi");

  public SpokenLanguage {
    Checks.notNull(value, LearningContentMessages.Fields.VALUE);
    if (!BASE.matcher(value).matches()) {
      throw new IllegalArgumentException(LearningContentMessages.LANGUAGE_CODE_UNSUPPORTED);
    }
  }

  /** Empty for null, for text that is no language tag and for a tag that names no language. */
  public static Optional<SpokenLanguage> of(final String tag) {
    if (tag == null || !TAG.matcher(tag).matches()) {
      return Optional.empty();
    }
    final String primary = tag.split("-", 2)[0].toLowerCase(Locale.ROOT);
    if (NO_LANGUAGE.contains(primary)) {
      return Optional.empty();
    }
    return Optional.of(new SpokenLanguage(RENAMED.getOrDefault(primary, primary)));
  }
}
