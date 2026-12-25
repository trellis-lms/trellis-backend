package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.dto.TranslationEngine;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.TranscriptWord;
import java.time.Instant;
import java.util.List;

/**
 * A machine translation of one ready transcript into one language. Its segments mirror the
 * transcript's timeline one to one, so the study screen can show the pair line by line. A browser's
 * one gives way to the server's; the server's is final.
 *
 * @param id null before it is saved
 * @param words words worth learning from these segments; only a server translation has any
 * @param contributedByLearnerId the learner whose browser translated it; null for a server
 *     translation
 */
public record TranscriptTranslation(
    Long id,
    long transcriptId,
    LanguageCode targetLanguage,
    TranslationEngine engine,
    List<TranscriptSegment> segments,
    List<TranscriptWord> words,
    Instant createdAt,
    Long contributedByLearnerId) {

  public TranscriptTranslation {
    Checks.notNull(targetLanguage, LearningContentMessages.Fields.TARGET_LANGUAGE);
    Checks.notNull(engine, LearningContentMessages.Fields.ENGINE);
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
    segments = List.copyOf(segments);
    words = List.copyOf(words);
  }

  /** Whether the server wrote it, which makes it the last word for its language. */
  public boolean isServerMade() {
    return engine == TranslationEngine.SERVER_MACHINE;
  }
}
