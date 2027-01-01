package io.trellis.learningcontent.infrastructure.persistence.wordmeaning;

import io.trellis.learningcontent.api.dto.WordClass;
import io.trellis.learningcontent.domain.wordmeaning.value.PronunciationSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code word_meaning}: a claimed or answered word of one line. */
@Entity
@Table(name = "word_meaning")
@Getter
@NoArgsConstructor
public class WordMeaningEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "word_key", nullable = false, length = 200)
  private String wordKey;

  @Column(name = "line_hash", nullable = false, length = 64)
  private String lineHash;

  @Column(name = "source_language", nullable = false, length = 16)
  private String sourceLanguage;

  @Column(name = "target_language", nullable = false, length = 16)
  private String targetLanguage;

  @Column(name = "claimed_at", nullable = false)
  private Instant claimedAt;

  @Column(name = "answered", nullable = false)
  private boolean answered;

  @Column(name = "meaning", length = 500)
  private String meaning;

  @Enumerated(EnumType.STRING)
  @Column(name = "word_class", length = 16)
  private WordClass wordClass;

  @Column(name = "explanation", length = 500)
  private String explanation;

  @Column(name = "pronunciation", length = 200)
  private String pronunciation;

  @Column(name = "reading", length = 200)
  private String reading;

  @Column(name = "dictionary_word", length = 200)
  private String dictionaryWord;

  @Enumerated(EnumType.STRING)
  @Column(name = "pronunciation_source", length = 16)
  private PronunciationSource pronunciationSource;

  @Column(name = "dictionary_missed", nullable = false)
  private boolean dictionaryMissed;
}
