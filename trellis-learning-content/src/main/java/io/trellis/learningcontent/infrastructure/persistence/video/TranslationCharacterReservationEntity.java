package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationReservationState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A row of {@code translation_provider_character_reservation}: one request's booking. */
@Entity
@Table(name = "translation_provider_character_reservation")
@Getter
@NoArgsConstructor
public class TranslationCharacterReservationEntity {
  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "idempotency_key", nullable = false, length = 64)
  private String key;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 16)
  private TranslationAiProvider provider;

  @Column(name = "usage_month", nullable = false)
  private LocalDate usageMonth;

  @Column(name = "characters", nullable = false)
  private long characters;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false, length = 8)
  private TranslationReservationState state;

  @Column(name = "reserved_at", nullable = false)
  private Instant reservedAt;
}
