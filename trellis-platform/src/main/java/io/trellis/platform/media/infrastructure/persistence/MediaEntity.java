package io.trellis.platform.media.infrastructure.persistence;

import io.trellis.platform.media.application.model.MediaStatus;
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

/** Row of {@code media}: one stored picture and who owns it. */
@Entity
@Table(name = "media")
@Getter
@Setter
@NoArgsConstructor
public class MediaEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "media_ids")
  @SequenceGenerator(name = "media_ids", sequenceName = "media_id_seq", allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "object_key", nullable = false)
  private String objectKey;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private MediaStatus status;

  @Column(name = "content_type", nullable = false)
  private String contentType;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @Column(name = "width")
  private Integer width;

  @Column(name = "height")
  private Integer height;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
