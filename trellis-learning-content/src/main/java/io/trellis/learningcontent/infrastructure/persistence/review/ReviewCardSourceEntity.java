package io.trellis.learningcontent.infrastructure.persistence.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code review_card_source}, appended by a native insert that skips a sentence the card
 * already has.
 */
@Entity
@Table(name = "review_card_source")
@Getter
@Setter
@NoArgsConstructor
public class ReviewCardSourceEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "card_id", nullable = false)
  private long cardId;

  @Column(name = "learner_id", nullable = false)
  private long learnerId;

  @Column(name = "sentence", nullable = false)
  private String sentence;

  @Column(name = "youtube_video_id", nullable = false)
  private String youtubeVideoId;

  @Column(name = "transcript_id")
  private Long transcriptId;

  @Column(name = "segment_start_ms", nullable = false)
  private long segmentStartMs;

  @Column(name = "segment_end_ms", nullable = false)
  private long segmentEndMs;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
