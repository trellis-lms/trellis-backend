package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.domain.teachingclass.model.InviteState;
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

/** Row of {@code teaching_class_invite}. */
@Entity
@Table(name = "teaching_class_invite")
@Getter
@Setter
@NoArgsConstructor
public class TeachingClassInviteEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "teaching_class_invite_ids")
  @SequenceGenerator(
      name = "teaching_class_invite_ids",
      sequenceName = "teaching_class_invite_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "class_id", nullable = false)
  private Long classId;

  @Column(name = "code", nullable = false, length = 6)
  private String code;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false, length = 16)
  private InviteState state;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "created_by", nullable = false)
  private Long createdBy;

  @Column(name = "accepted_by")
  private Long acceptedBy;

  @Column(name = "accepted_at")
  private Instant acceptedAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
