package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionChangeKind;
import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code caption_source_change}; the rows of one save share a change set id. */
@Entity
@Table(name = "caption_source_change")
@Getter
@NoArgsConstructor
public class CaptionSourceChangeEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "change_set_id", nullable = false)
  private Long changeSetId;

  @Column(name = "ordinal", nullable = false)
  private int ordinal;

  @Enumerated(EnumType.STRING)
  @Column(name = "kind", nullable = false, length = 16)
  private CaptionChangeKind kind;

  @Enumerated(EnumType.STRING)
  @Column(name = "source", length = 16)
  private CaptionSource source;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", length = 16)
  private CaptionProvider provider;

  @Column(name = "changed_by")
  private Long changedBy;

  @Column(name = "changed_at", nullable = false)
  private Instant changedAt;
}
