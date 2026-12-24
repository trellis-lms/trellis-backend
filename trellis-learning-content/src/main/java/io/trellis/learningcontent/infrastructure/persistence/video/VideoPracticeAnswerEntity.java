package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Row of {@code video_practice_answer}. Rows are appended by a native insert (the JSONB cast), so
 * the entity has no id generator; it exists for the history reads.
 */
@Entity
@Table(name = "video_practice_answer")
@Getter
@Setter
@NoArgsConstructor
public class VideoPracticeAnswerEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private long learnerId;

  @Column(name = "youtube_video_id", nullable = false, length = 11)
  private String youtubeVideoId;

  @Column(name = "transcript_id")
  private Long transcriptId;

  @Column(name = "language", nullable = false, length = 35)
  private String language;

  @Enumerated(EnumType.STRING)
  @Column(name = "exercise_kind", nullable = false, length = 32)
  private PracticeExerciseKind exerciseKind;

  @Column(name = "segment_start_ms", nullable = false)
  private long segmentStartMs;

  @Column(name = "segment_end_ms", nullable = false)
  private long segmentEndMs;

  @Column(name = "sentence", nullable = false, length = 1000)
  private String sentence;

  // The JSON text of the answers array; the query adapter turns it into a list.
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "answers", nullable = false)
  private String answers;

  @Column(name = "correct_count", nullable = false)
  private int correctCount;

  @Column(name = "total_count", nullable = false)
  private int totalCount;

  @Column(name = "score", nullable = false)
  private int score;

  @Column(name = "answered_at", nullable = false)
  private Instant answeredAt;

  @Column(name = "study_date", nullable = false)
  private LocalDate studyDate;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", nullable = false, length = 16)
  private PracticeOutcome outcome;

  @Enumerated(EnumType.STRING)
  @Column(name = "self_rating", length = 8)
  private SelfRating selfRating;

  @Enumerated(EnumType.STRING)
  @Column(name = "context", nullable = false, length = 16)
  private PracticeContext context;

  @Column(name = "sentence_key", length = 1000)
  private String sentenceKey;
}
