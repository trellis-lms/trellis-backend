package io.trellis.learningcontent.infrastructure.persistence.videolesson;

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

/** Row of {@code video_assignment_reminder}. */
@Entity
@Table(name = "video_assignment_reminder")
@Getter
@Setter
@NoArgsConstructor
public class VideoAssignmentReminderEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_assignment_reminder_ids")
  @SequenceGenerator(
      name = "video_assignment_reminder_ids",
      sequenceName = "video_assignment_reminder_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "assignment_id", nullable = false)
  private Long assignmentId;

  @Column(name = "text", nullable = false, length = 500)
  private String text;

  @Column(name = "sent_by", nullable = false)
  private Long sentBy;

  @Column(name = "sent_at", nullable = false)
  private Instant sentAt;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "recipient_ids", nullable = false, columnDefinition = "jsonb")
  private List<Long> recipientIds;
}
