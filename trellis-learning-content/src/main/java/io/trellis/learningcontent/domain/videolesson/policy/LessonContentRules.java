package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * What lesson content must satisfy. A draft may be incomplete, so it is held only to the video, the
 * language, well-formed cues and what can be stored; saving adds what a class needs. Every broken
 * rule is reported, except that faulty cues are listed only up to {@link #MAX_REPORTED_CUES}.
 */
public final class LessonContentRules {
  public static final int MAX_CUES = 10_000;
  public static final int MAX_CUE_TEXT = 1_000;
  public static final int MAX_TOTAL_TEXT = 1_000_000;
  public static final int MAX_TOTAL_READINGS = 2_000_000;
  public static final int MAX_READING = 200;
  public static final int MAX_REPORTED_CUES = 20;

  public static final int MAX_TITLE = 160;
  public static final int MAX_KEY_SENTENCES = 12;
  public static final int MAX_WORDS = 30;
  public static final int MAX_WORD = 60;
  public static final int MAX_MEANING = 200;
  public static final int MAX_WORD_ID = 64;

  // Looser than a saved lesson, so an autosave does not fail while the teacher is still typing.
  public static final int MAX_DRAFT_TITLE = VideoLimits.MAX_TITLE;
  public static final int MAX_DRAFT_WORDS = 200;
  public static final int MAX_DRAFT_WORD_TEXT = 1_000;

  public static final String REQUIRED = "REQUIRED";
  public static final String INVALID = "INVALID";
  public static final String UNSUPPORTED = "UNSUPPORTED";
  public static final String TOO_LONG = "TOO_LONG";
  public static final String TOO_MANY = "TOO_MANY";
  public static final String OUT_OF_RANGE = "OUT_OF_RANGE";
  public static final String MISMATCH = "MISMATCH";
  public static final String DUPLICATE = "DUPLICATE";

  private static final String FIELD_VIDEO_ID = "videoId";
  private static final String FIELD_TITLE = "title";
  private static final String FIELD_CHANNEL = "channelName";
  private static final String FIELD_DURATION = "durationSeconds";
  private static final String FIELD_LANGUAGE = "language";
  private static final String FIELD_CUES = "cues";
  private static final String FIELD_KEYS = "keyCueIndexes";
  private static final String FIELD_WORDS = "words";
  private static final String FIELD_CONVERTED_FROM = "convertedFrom";

  private LessonContentRules() {}

  public static void checkDraft(final LessonContent content, final Violations violations) {
    checkShape(content, violations);
    violations.check(
        content.title().length() <= MAX_DRAFT_TITLE && isStorable(content.title()),
        FIELD_TITLE,
        TOO_LONG,
        "title must be at most " + MAX_DRAFT_TITLE + " characters");
    violations.check(
        content.keyCueIndexes().size() <= MAX_CUES
            && content.keyCueIndexes().stream().allMatch(index -> index >= 0),
        FIELD_KEYS,
        INVALID,
        "key sentences must be indexes of cues");

    if (content.words().size() > MAX_DRAFT_WORDS) {
      violations.add(FIELD_WORDS, TOO_MANY, "too many words");
      return;
    }
    checkWordIds(content, violations);
    for (int index = 0; index < content.words().size(); index++) {
      final LessonWord word = content.words().get(index);
      violations.check(
          isDraftText(word.word()) && isDraftText(word.meaning()) && word.cueIndex() >= 0,
          FIELD_WORDS + "[" + index + "]",
          INVALID,
          "a word needs a text, a meaning and a sentence");
    }
  }

  public static void checkSave(final LessonContent content, final Violations violations) {
    checkShape(content, violations);
    final String title = content.title().strip();
    violations.check(
        isWithin(title, MAX_TITLE),
        FIELD_TITLE,
        INVALID,
        "title must be 1 to " + MAX_TITLE + " characters");
    violations.check(!content.cues().isEmpty(), FIELD_CUES, REQUIRED, "a lesson needs captions");
    violations.check(
        content.cues().stream().allMatch(cue -> cue.text() == null || !cue.text().isBlank()),
        FIELD_CUES,
        REQUIRED,
        "no caption may be empty");
    checkKeySentences(content, violations);
    checkSavedWords(content, violations);
  }

  private static void checkKeySentences(final LessonContent content, final Violations violations) {
    final int count = content.keySentenceCount();
    violations.check(
        count >= 1 && count <= MAX_KEY_SENTENCES,
        FIELD_KEYS,
        OUT_OF_RANGE,
        "choose 1 to " + MAX_KEY_SENTENCES + " key sentences");
    violations.check(
        content.keyCueIndexes().stream()
            .allMatch(index -> index >= 0 && index < content.cues().size()),
        FIELD_KEYS,
        MISMATCH,
        "every key sentence must be one of the captions");
  }

  private static void checkSavedWords(final LessonContent content, final Violations violations) {
    if (content.words().size() > MAX_WORDS) {
      violations.add(FIELD_WORDS, TOO_MANY, "a lesson has at most " + MAX_WORDS + " words");
      return;
    }
    checkWordIds(content, violations);
    for (int index = 0; index < content.words().size(); index++) {
      final LessonWord word = content.words().get(index);
      final String at = FIELD_WORDS + "[" + index + "]";
      violations.check(
          word.word() != null && isWithin(word.word().strip(), MAX_WORD),
          at + ".word",
          INVALID,
          "a word must be 1 to " + MAX_WORD + " characters");
      violations.check(
          word.meaning() != null && isWithin(word.meaning().strip(), MAX_MEANING),
          at + ".meaning",
          INVALID,
          "a meaning must be 1 to " + MAX_MEANING + " characters");
      violations.check(
          word.cueIndex() >= 0 && word.cueIndex() < content.cues().size(),
          at + ".cueIndex",
          MISMATCH,
          "the word's sentence must be one of the captions");
    }
  }

  private static void checkWordIds(final LessonContent content, final Violations violations) {
    final Set<String> seen = new HashSet<>();
    boolean wellFormed = true;
    boolean unique = true;
    for (final LessonWord word : content.words()) {
      wellFormed &= isWithin(word.id(), MAX_WORD_ID);
      unique &= seen.add(word.id());
    }
    violations.check(
        wellFormed,
        FIELD_WORDS,
        INVALID,
        "every word needs an id of at most " + MAX_WORD_ID + " characters");
    violations.check(unique, FIELD_WORDS, DUPLICATE, "word ids must differ");
  }

  private static void checkShape(final LessonContent content, final Violations violations) {
    violations.check(
        YoutubeVideoId.isValid(content.videoId()),
        FIELD_VIDEO_ID,
        INVALID,
        "videoId must be a YouTube video id");
    violations.check(
        LanguageCode.isSupported(content.language()),
        FIELD_LANGUAGE,
        UNSUPPORTED,
        "language is not supported");
    violations.check(
        content.convertedFrom() == null || LanguageCode.isSupported(content.convertedFrom()),
        FIELD_CONVERTED_FROM,
        UNSUPPORTED,
        "convertedFrom is not a supported language");
    violations.check(
        content.channelName().length() <= VideoLimits.MAX_CHANNEL
            && isStorable(content.channelName()),
        FIELD_CHANNEL,
        TOO_LONG,
        "channelName must be at most " + VideoLimits.MAX_CHANNEL + " characters");
    violations.check(
        content.durationSeconds() >= 0
            && content.durationSeconds() <= VideoLimits.MAX_TIMELINE_MS / 1_000,
        FIELD_DURATION,
        OUT_OF_RANGE,
        "durationSeconds is out of range");
    checkCues(content, violations);
  }

  private static void checkCues(final LessonContent content, final Violations violations) {
    if (content.cues().size() > MAX_CUES) {
      violations.add(FIELD_CUES, TOO_MANY, "a lesson has at most " + MAX_CUES + " captions");
      return;
    }

    long totalText = 0;
    long totalReadings = 0;
    int faulty = 0;
    for (int index = 0; index < content.cues().size(); index++) {
      final LessonCue cue = content.cues().get(index);
      totalText += length(cue.text()) + length(cue.translation());
      for (final ReadingPiece piece : cue.readingPieces()) {
        totalReadings += readingsOf(piece).mapToLong(String::length).sum();
      }
      if (faulty < MAX_REPORTED_CUES && !isWellFormed(cue)) {
        faulty++;
        violations.add(
            FIELD_CUES + "[" + index + "]",
            INVALID,
            "a caption needs text of at most "
                + MAX_CUE_TEXT
                + " characters, 0 <= startMs < endMs, and readings that spell its text");
      }
    }
    violations.check(
        totalText <= MAX_TOTAL_TEXT,
        FIELD_CUES,
        TOO_LONG,
        "captions and translations may hold at most " + MAX_TOTAL_TEXT + " characters in all");
    violations.check(
        totalReadings <= MAX_TOTAL_READINGS, FIELD_CUES, TOO_LONG, "the readings are too long");
  }

  private static boolean isWellFormed(final LessonCue cue) {
    final String text = cue.text();
    if (text == null || text.length() > MAX_CUE_TEXT || !isStorable(text)) {
      return false;
    }
    final String translation = cue.translation();
    if (translation != null && (translation.length() > MAX_CUE_TEXT || !isStorable(translation))) {
      return false;
    }
    return cue.startMs() >= 0
        && cue.endMs() > cue.startMs()
        && cue.endMs() <= VideoLimits.MAX_TIMELINE_MS
        && hasSoundPieces(cue);
  }

  private static boolean hasSoundPieces(final LessonCue cue) {
    if (cue.readingPieces().isEmpty()) {
      return true;
    }
    return cue.readingPieces().stream()
            .allMatch(
                piece ->
                    piece.text() != null
                        && !piece.text().isEmpty()
                        && isStorable(piece.text())
                        && readingsOf(piece).allMatch(value -> isWithin(value, MAX_READING)))
        && new ReadingLine(cue.readingPieces()).spells(cue.text());
  }

  private static Stream<String> readingsOf(final ReadingPiece piece) {
    final Readings readings = piece.readings();
    return readings == null
        ? Stream.empty()
        : Stream.of(readings.kana(), readings.pinyin(), readings.zhuyin())
            .filter(value -> value != null);
  }

  private static boolean isWithin(final String value, final int max) {
    return value != null && !value.isBlank() && value.length() <= max && isStorable(value);
  }

  private static boolean isDraftText(final String value) {
    return value != null && value.length() <= MAX_DRAFT_WORD_TEXT && isStorable(value);
  }

  // PostgreSQL refuses U+0000 and half a surrogate pair in text and jsonb.
  private static boolean isStorable(final String value) {
    return value
        .codePoints()
        .noneMatch(
            point ->
                point == 0 || point >= Character.MIN_SURROGATE && point <= Character.MAX_SURROGATE);
  }

  private static int length(final String value) {
    return value == null ? 0 : value.length();
  }
}
