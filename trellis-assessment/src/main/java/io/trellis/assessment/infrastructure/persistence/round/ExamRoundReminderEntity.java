package io.trellis.assessment.infrastructure.persistence.round;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code exam_round_reminder}. */
@Entity
@Table(name = "exam_round_reminder")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundReminderEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_reminder_ids")
  @SequenceGenerator(
      name = "exam_round_reminder_ids",
      sequenceName = "exam_round_reminder_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "text", nullable = false)
  private String text;

  @Column(name = "sent_by", nullable = false)
  private Long sentBy;

  @Column(name = "sent_at", nullable = false)
  private Instant sentAt;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "recipient_ids", nullable = false, columnDefinition = "jsonb")
  private List<Long> recipientIds;
}
