package io.trellis.identity.infrastructure.persistence.feedback;

import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;
import jakarta.persistence.Column;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityResult;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code user_feedback}. {@code userId} is a plain column (ADR 0004). {@code version} is
 * checked by the update statement itself.
 */
@Entity
@Table(name = "user_feedback")
@Getter
@Setter
@NoArgsConstructor
@SqlResultSetMapping(
    name = FeedbackEntity.WITH_SENDER,
    entities = @EntityResult(entityClass = FeedbackEntity.class),
    columns = {
      @ColumnResult(name = "sender_name", type = String.class),
      @ColumnResult(name = "sender_email", type = String.class)
    })
public class FeedbackEntity {
  public static final String WITH_SENDER = "FeedbackWithSender";

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_feedback_ids")
  @SequenceGenerator(
      name = "user_feedback_ids",
      sequenceName = "user_feedback_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(name = "kind", nullable = false, length = 16)
  private FeedbackKind kind;

  @Column(name = "message", nullable = false, length = 2000)
  private String message;

  @Column(name = "page_path", length = 500)
  private String pagePath;

  @Column(name = "ui_language", nullable = false, length = 16)
  private String uiLanguage;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false, length = 8)
  private FeedbackState state;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
