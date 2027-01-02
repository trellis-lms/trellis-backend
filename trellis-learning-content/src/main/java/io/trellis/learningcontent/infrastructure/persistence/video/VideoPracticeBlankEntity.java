package io.trellis.learningcontent.infrastructure.persistence.video;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code video_practice_blank}: one marked blank of a fill-in answer. */
@Entity
@Table(name = "video_practice_blank")
@Getter
@Setter
@NoArgsConstructor
public class VideoPracticeBlankEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_practice_blank_ids")
  @SequenceGenerator(
      name = "video_practice_blank_ids",
      sequenceName = "video_practice_blank_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "answer_id", nullable = false)
  private long answerId;

  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "start_offset", nullable = false)
  private int startOffset;

  @Column(name = "end_offset", nullable = false)
  private int endOffset;

  @Column(name = "expected", nullable = false, length = 1000)
  private String expected;

  @Column(name = "typed", nullable = false, length = 1000)
  private String typed;

  @Column(name = "is_correct", nullable = false)
  private boolean correct;
}
