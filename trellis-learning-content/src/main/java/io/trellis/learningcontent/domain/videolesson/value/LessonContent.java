package io.trellis.learningcontent.domain.videolesson.value;

import java.util.List;

/**
 * What a lesson is made of. A draft may hold any part of it; {@code LessonContentRules} says what a
 * saved lesson needs.
 *
 * @param transcriptId the stored transcript the captions came from, or null
 * @param convertedFrom the script the captions came in before the teacher switched it, or null
 * @param readingStyle null unless the lesson shows Chinese readings
 */
public record LessonContent(
    String videoId,
    String title,
    String channelName,
    int durationSeconds,
    String language,
    String transcriptId,
    List<LessonCue> cues,
    List<Integer> keyCueIndexes,
    List<LessonWord> words,
    String convertedFrom,
    ReadingStyle readingStyle) {
  public LessonContent {
    title = title == null ? "" : title;
    channelName = channelName == null ? "" : channelName;
    transcriptId = transcriptId == null || transcriptId.isBlank() ? null : transcriptId;
    cues = cues == null ? List.of() : List.copyOf(cues);
    keyCueIndexes = keyCueIndexes == null ? List.of() : List.copyOf(keyCueIndexes);
    words = words == null ? List.of() : List.copyOf(words);
  }

  public int keySentenceCount() {
    return (int) keyCueIndexes.stream().distinct().count();
  }

  /** The form a saved lesson takes: trimmed, with the key sentences once each in caption order. */
  public LessonContent tidied() {
    return new LessonContent(
        videoId,
        title.strip(),
        channelName,
        durationSeconds,
        language,
        transcriptId,
        cues,
        keyCueIndexes.stream().distinct().sorted().toList(),
        words.stream().map(LessonWord::tidied).toList(),
        convertedFrom,
        readingStyle);
  }
}
