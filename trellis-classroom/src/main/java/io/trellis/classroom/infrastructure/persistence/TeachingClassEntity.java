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

/** Row of {@code teaching_class}. */
@Entity
@Table(name = "teaching_class")
@Getter
@Setter
@NoArgsConstructor
public class TeachingClassEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "teaching_class_ids")
  @SequenceGenerator(
      name = "teaching_class_ids",
      sequenceName = "teaching_class_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "name", nullable = false, length = 120)
  private String name;

  @Column(name = "description", length = 1000)
  private String description;

  @Column(name = "archived_at")
  private Instant archivedAt;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
