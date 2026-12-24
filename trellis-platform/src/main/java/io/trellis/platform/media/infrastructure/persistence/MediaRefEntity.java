package io.trellis.platform.media.infrastructure.persistence;

import io.trellis.platform.media.api.MediaField;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code media_ref}: one field of one owner that shows a picture. */
@Entity
@Table(name = "media_ref")
@Getter
@Setter
@NoArgsConstructor
public class MediaRefEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "media_ref_ids")
  @SequenceGenerator(name = "media_ref_ids", sequenceName = "media_ref_id_seq", allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "media_id", nullable = false)
  private Long mediaId;

  @Column(name = "owner_module", nullable = false)
  private String ownerModule;

  @Column(name = "owner_type", nullable = false)
  private String ownerType;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Enumerated(EnumType.STRING)
  @Column(name = "field", nullable = false)
  private MediaField field;
}
