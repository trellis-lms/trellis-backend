package io.trellis.assessment.infrastructure.persistence.question;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Row of {@code question_revision}, written once. {@code content} and {@code answerKey} are two
 * columns so a learner read can select the first without the second; the key is stored encrypted.
 */
@Entity
@Table(name = "question_revision")
@Getter
@Setter
@NoArgsConstructor
public class QuestionRevisionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_revision_ids")
  @SequenceGenerator(
      name = "question_revision_ids",
      sequenceName = "question_revision_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "question_id", nullable = false)
  private Long questionId;

  @Column(name = "number", nullable = false)
  private int number;

  @Enumerated(EnumType.STRING)
  @Column(name = "question_type", nullable = false, length = 24)
  private QuestionType type;

  @Column(name = "prompt", nullable = false, columnDefinition = "text")
  private String prompt;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "content", nullable = false, columnDefinition = "jsonb")
  private String content;

  @Column(name = "answer_key_id", nullable = false, length = 40)
  private String answerKeyId;

  @Column(name = "answer_key_nonce", nullable = false)
  private byte[] answerKeyNonce;

  @Column(name = "answer_key", nullable = false)
  private byte[] answerKey;

  @Column(name = "explanation", columnDefinition = "text")
  private String explanation;

  @Column(name = "subject", length = 120)
  private String subject;

  @Column(name = "topic", length = 120)
  private String topic;

  @Enumerated(EnumType.STRING)
  @Column(name = "difficulty", length = 8)
  private QuestionDifficulty difficulty;

  @Column(name = "language", length = 16)
  private String language;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
