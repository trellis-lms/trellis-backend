package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.domain.review.model.CardState;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.PartOfSpeech;
import io.trellis.learningcontent.domain.review.model.TopicChoice;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Row of {@code review_card}. Written by native statements (the JSONB cast and the version guard),
 * so the id has no generator here.
 */
@Entity
@Table(name = "review_card")
@Getter
@Setter
@NoArgsConstructor
public class ReviewCardEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private long learnerId;

  @Enumerated(EnumType.STRING)
  @Column(name = "card_type", nullable = false)
  private CardType cardType;

  @Column(name = "language", nullable = false)
  private String language;

  @Column(name = "card_key", nullable = false)
  private String cardKey;

  @Column(name = "surface", nullable = false)
  private String surface;

  @Column(name = "meaning", nullable = false)
  private String meaning;

  @Column(name = "note", nullable = false)
  private String note;

  @Enumerated(EnumType.STRING)
  @Column(name = "part_of_speech")
  private PartOfSpeech partOfSpeech;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "pronunciation", nullable = false)
  private String pronunciation;

  @Column(name = "search_text", nullable = false)
  private String searchText;

  @Enumerated(EnumType.STRING)
  @Column(name = "topic")
  private WordTopic topic;

  @Enumerated(EnumType.STRING)
  @Column(name = "topic_choice", nullable = false)
  private TopicChoice topicChoice;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "topic_suggestions", nullable = false)
  private String topicSuggestions;

  @Enumerated(EnumType.STRING)
  @Column(name = "deck_kind", nullable = false)
  private DeckKind deckKind;

  @Column(name = "youtube_video_id")
  private String youtubeVideoId;

  @Column(name = "transcript_id")
  private Long transcriptId;

  @Column(name = "segment_start_ms")
  private Long segmentStartMs;

  @Column(name = "segment_end_ms")
  private Long segmentEndMs;

  @Column(name = "lesson_id")
  private Long lessonId;

  @Column(name = "lesson_title")
  private String lessonTitle;

  @Column(name = "video_title")
  private String videoTitle;

  @Column(name = "spoken_in_video")
  private Boolean spokenInVideo;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false)
  private CardState state;

  @Column(name = "suspended_at")
  private Instant suspendedAt;

  @Column(name = "buried_until")
  private Instant buriedUntil;

  @Column(name = "due_at", nullable = false)
  private Instant dueAt;

  @Column(name = "stability", nullable = false)
  private double stability;

  @Column(name = "difficulty", nullable = false)
  private double difficulty;

  @Column(name = "reps", nullable = false)
  private int reps;

  @Column(name = "lapses", nullable = false)
  private int lapses;

  @Column(name = "learning_step", nullable = false)
  private int learningStep;

  @Column(name = "scheduled_days", nullable = false)
  private int scheduledDays;

  @Column(name = "last_reviewed_at")
  private Instant lastReviewedAt;

  @Column(name = "list_due", nullable = false, insertable = false, updatable = false)
  private Instant listDue;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "version", nullable = false)
  private long version;
}
