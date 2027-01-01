package io.trellis.learningcontent.infrastructure.persistence.wordmeaning;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code word_meaning} (ADR 0004). */
public interface WordMeaningJpaRepository extends JpaRepository<WordMeaningEntity, Long> {
  @Query(
      value =
          """
          SELECT m.* FROM word_meaning m
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND m.answered
          """,
      nativeQuery = true)
  Optional<WordMeaningEntity> findAnswered(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target);

  @Query(
      value =
          """
          SELECT count(*) FROM word_meaning
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND NOT answered
          """,
      nativeQuery = true)
  long countClaimed(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO word_meaning AS m
              (word_key, line_hash, source_language, target_language, claimed_at, answered)
          VALUES (:word, :line, :source, :target, :now, FALSE)
          ON CONFLICT ON CONSTRAINT uq_word_meaning_key DO UPDATE
             SET claimed_at = EXCLUDED.claimed_at
           WHERE NOT m.answered AND m.claimed_at < :staleBefore
          """,
      nativeQuery = true)
  int claim(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target,
      @Param("now") Instant now,
      @Param("staleBefore") Instant staleBefore);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE word_meaning
             SET answered = TRUE, meaning = :meaning, word_class = :wordClass,
                 explanation = :explanation, pronunciation = :pronunciation, reading = :reading,
                 dictionary_word = :dictionaryWord, pronunciation_source = :pronunciationSource,
                 dictionary_missed = :dictionaryMissed
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND NOT answered AND claimed_at = :claimedAt
          """,
      nativeQuery = true)
  void complete(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target,
      @Param("claimedAt") Instant claimedAt,
      @Param("meaning") String meaning,
      @Param("wordClass") String wordClass,
      @Param("explanation") String explanation,
      @Param("pronunciation") String pronunciation,
      @Param("reading") String reading,
      @Param("dictionaryWord") String dictionaryWord,
      @Param("pronunciationSource") String pronunciationSource,
      @Param("dictionaryMissed") boolean dictionaryMissed);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE word_meaning
             SET claimed_at = :now
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND answered AND (pronunciation = '' OR dictionary_missed)
             AND claimed_at < :askedBefore
          """,
      nativeQuery = true)
  int claimRetry(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target,
      @Param("now") Instant now,
      @Param("askedBefore") Instant askedBefore);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE word_meaning
             SET pronunciation = :pronunciation, reading = :reading,
                 pronunciation_source = :pronunciationSource
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND answered AND pronunciation = ''
          """,
      nativeQuery = true)
  void pronounce(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target,
      @Param("pronunciation") String pronunciation,
      @Param("reading") String reading,
      @Param("pronunciationSource") String pronunciationSource);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE word_meaning
             SET meaning = :meaning, word_class = :wordClass, explanation = :explanation,
                 pronunciation = :pronunciation, reading = :reading,
                 dictionary_word = :dictionaryWord, pronunciation_source = :pronunciationSource,
                 dictionary_missed = FALSE
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND answered AND dictionary_missed
          """,
      nativeQuery = true)
  void redo(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target,
      @Param("meaning") String meaning,
      @Param("wordClass") String wordClass,
      @Param("explanation") String explanation,
      @Param("pronunciation") String pronunciation,
      @Param("reading") String reading,
      @Param("dictionaryWord") String dictionaryWord,
      @Param("pronunciationSource") String pronunciationSource);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM word_meaning
           WHERE word_key = :word AND line_hash = :line
             AND source_language = :source AND target_language = :target
             AND NOT answered AND claimed_at = :claimedAt
          """,
      nativeQuery = true)
  void release(
      @Param("word") String word,
      @Param("line") String line,
      @Param("source") String source,
      @Param("target") String target,
      @Param("claimedAt") Instant claimedAt);
}
