package io.trellis.learningcontent.infrastructure.persistence.wordmeaning;

import io.trellis.learningcontent.application.wordmeaning.port.WordMeaningRepository;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaning;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaningKey;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaWordMeaningRepository implements WordMeaningRepository {
  private final WordMeaningJpaRepository meanings;

  @Override
  public Optional<WordMeaning> find(final WordMeaningKey key) {
    return meanings
        .findAnswered(key.word(), key.lineHash(), key.sourceLanguage(), key.targetLanguage())
        .map(
            entity ->
                new WordMeaning(
                    entity.getMeaning(),
                    entity.getWordClass(),
                    entity.getExplanation(),
                    entity.getPronunciation(),
                    entity.getReading(),
                    entity.getDictionaryWord(),
                    entity.getPronunciationSource(),
                    entity.isDictionaryMissed()));
  }

  @Override
  public boolean claim(final WordMeaningKey key, final Instant now, final Instant staleBefore) {
    return meanings.claim(
            key.word(),
            key.lineHash(),
            key.sourceLanguage(),
            key.targetLanguage(),
            now,
            staleBefore)
        == 1;
  }

  @Override
  public boolean isClaimed(final WordMeaningKey key) {
    return meanings.countClaimed(
            key.word(), key.lineHash(), key.sourceLanguage(), key.targetLanguage())
        > 0;
  }

  @Override
  public void complete(
      final WordMeaningKey key, final Instant claimedAt, final WordMeaning meaning) {
    meanings.complete(
        key.word(),
        key.lineHash(),
        key.sourceLanguage(),
        key.targetLanguage(),
        claimedAt,
        meaning.meaning(),
        meaning.wordClass().name(),
        meaning.explanation(),
        meaning.pronunciation(),
        meaning.reading(),
        meaning.dictionaryWord(),
        meaning.pronunciationSource().name(),
        meaning.dictionaryMissed());
  }

  @Override
  public boolean claimRetry(
      final WordMeaningKey key, final Instant now, final Instant askedBefore) {
    return meanings.claimRetry(
            key.word(),
            key.lineHash(),
            key.sourceLanguage(),
            key.targetLanguage(),
            now,
            askedBefore)
        == 1;
  }

  @Override
  public void pronounce(final WordMeaningKey key, final WordMeaning meaning) {
    meanings.pronounce(
        key.word(),
        key.lineHash(),
        key.sourceLanguage(),
        key.targetLanguage(),
        meaning.pronunciation(),
        meaning.reading(),
        meaning.pronunciationSource().name());
  }

  @Override
  public void redo(final WordMeaningKey key, final WordMeaning meaning) {
    meanings.redo(
        key.word(),
        key.lineHash(),
        key.sourceLanguage(),
        key.targetLanguage(),
        meaning.meaning(),
        meaning.wordClass().name(),
        meaning.explanation(),
        meaning.pronunciation(),
        meaning.reading(),
        meaning.dictionaryWord(),
        meaning.pronunciationSource().name());
  }

  @Override
  public void release(final WordMeaningKey key, final Instant claimedAt) {
    meanings.release(
        key.word(), key.lineHash(), key.sourceLanguage(), key.targetLanguage(), claimedAt);
  }
}
