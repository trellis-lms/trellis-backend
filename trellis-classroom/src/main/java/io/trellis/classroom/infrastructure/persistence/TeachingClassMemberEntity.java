package io.trellis.classroom.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code teaching_class_member}: one stay of a student in a class. */
@Entity
@Table(name = "teaching_class_member")
@Getter
@Setter
@NoArgsConstructor
public class TeachingClassMemberEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "teaching_class_member_ids")
  @SequenceGenerator(
      name = "teaching_class_member_ids",
      sequenceName = "teaching_class_member_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "class_id", nullable = false)
  private Long classId;

  @Column(name = "student_id", nullable = false)
  private Long studentId;

  @Column(name = "joined_at", nullable = false)
  private Instant joinedAt;

  @Column(name = "removed_at")
  private Instant removedAt;

  @Column(name = "joined_by_invite_id")
  private Long joinedByInviteId;
}
