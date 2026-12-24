package io.trellis.learningcontent.domain.video.value;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Which readings the captions of a language get, and so which fields a piece may carry. */
public enum ReadingScript {
  JAPANESE,
  SIMPLIFIED_CHINESE;

  // A region only: a script subtag such as ja-Latn is already romanised.
  private static final Pattern JAPANESE_TAG =
      Pattern.compile("^ja(-([a-z]{2}|[0-9]{3}))?$", Pattern.CASE_INSENSITIVE);

  // zh-TW, zh-Hant and zh-HK are Traditional or may be Cantonese: they get no readings.
  private static final Set<String> SIMPLIFIED_TAGS = Set.of("zh", "zh-cn", "zh-hans", "zh-sg");

  public static Optional<ReadingScript> of(final String languageTag) {
    if (JAPANESE_TAG.matcher(languageTag).matches()) {
      return Optional.of(JAPANESE);
    }
    if (SIMPLIFIED_TAGS.contains(languageTag.toLowerCase(Locale.ROOT))) {
      return Optional.of(SIMPLIFIED_CHINESE);
    }
    return Optional.empty();
  }

  /** Japanese has kana and nothing else; Chinese has pinyin and zhuyin together. */
  public boolean accepts(final Readings readings) {
    final boolean kana = readings.kana() != null;
    final boolean pinyin = readings.pinyin() != null;
    final boolean zhuyin = readings.zhuyin() != null;
    if (this == JAPANESE) {
      return kana && !pinyin && !zhuyin;
    }
    return !kana && pinyin && zhuyin;
  }
}
