package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationEngine;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.TranscriptTranslationRepository;
import io.trellis.learningcontent.domain.video.model.TranscriptTranslation;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.TranscriptWord;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Implements the translation port; writes are native {@code ON CONFLICT} statements. */
@Repository
@RequiredArgsConstructor
class JpaTranscriptTranslationRepository implements TranscriptTranslationRepository {
  private static final TypeReference<List<TranscriptSegment>> SEGMENT_LIST =
      new TypeReference<>() {};
  private static final TypeReference<List<TranscriptWord>> WORD_LIST = new TypeReference<>() {};

  private final VideoTranscriptTranslationJpaRepository translations;
  private final JsonMapper json;

  @Override
  public Optional<TranscriptTranslation> find(
      final long transcriptId, final LanguageCode targetLanguage) {
    return translations.findByTarget(transcriptId, targetLanguage.value()).map(this::toDomain);
  }

  @Override
  public List<String> targetsOf(final long transcriptId) {
    return translations.findTargets(transcriptId);
  }

  @Override
  public Optional<TranscriptTranslation> createIfAbsent(final TranscriptTranslation translation) {
    return translations
        .insertIfAbsent(
            translation.transcriptId(),
            translation.targetLanguage().value(),
            translation.engine().name(),
            json.writeValueAsString(translation.segments()),
            json.writeValueAsString(translation.words()),
            translation.createdAt(),
            translation.contributedByLearnerId())
        .map(
            id ->
                new TranscriptTranslation(
                    id,
                    translation.transcriptId(),
                    translation.targetLanguage(),
                    translation.engine(),
                    translation.segments(),
                    translation.words(),
                    translation.createdAt(),
                    translation.contributedByLearnerId()));
  }

  @Override
  public void saveServerTranslation(final TranscriptTranslation translation) {
    translations.insertOrReplace(
        translation.transcriptId(),
        translation.targetLanguage().value(),
        translation.engine().name(),
        json.writeValueAsString(translation.segments()),
        json.writeValueAsString(translation.words()),
        translation.createdAt(),
        TranslationEngine.BROWSER_ON_DEVICE.name());
  }

  private TranscriptTranslation toDomain(final VideoTranscriptTranslationEntity row) {
    final String segments =
        translations
            .findSegments(row.getId())
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.TRANSLATION_VANISHED_MID_READ));
    final String words =
        translations
            .findWords(row.getId())
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.TRANSLATION_VANISHED_MID_READ));
    return new TranscriptTranslation(
        row.getId(),
        row.getTranscriptId(),
        new LanguageCode(row.getTargetLanguage()),
        row.getEngine(),
        json.readValue(segments, SEGMENT_LIST),
        json.readValue(words, WORD_LIST),
        row.getCreatedAt(),
        row.getContributedByLearnerId());
  }
}
