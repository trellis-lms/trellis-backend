package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationReservationState;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRecord;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRepository;
import io.trellis.learningcontent.application.video.port.TranslationReservationRecord;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaTranslationCharacterRepository implements TranslationCharacterRepository {
  private final TranslationCharacterUsageJpaRepository usage;
  private final TranslationCharacterReservationJpaRepository reservations;

  @Override
  public boolean insertReservation(
      final String key,
      final TranslationAiProvider provider,
      final LocalDate month,
      final long characters,
      final Instant reservedAt) {
    return reservations.insert(key, provider.name(), month, characters, reservedAt) == 1;
  }

  @Override
  public Optional<TranslationReservationRecord> findReservation(final String key) {
    return reservations
        .findByKey(key)
        .map(TranslationProviderEntityMapper::toTranslationReservationRecord);
  }

  @Override
  public void deleteReservation(final String key) {
    reservations.deleteByKey(key);
  }

  @Override
  public boolean reserve(
      final TranslationAiProvider provider, final LocalDate month, final long characters) {
    usage.openMonth(provider.name(), month);
    return usage.reserve(provider.name(), month, characters) == 1;
  }

  @Override
  public void markRefused(final TranslationAiProvider provider, final LocalDate month) {
    usage.markRefused(provider.name(), month);
  }

  @Override
  public boolean close(final String key, final TranslationReservationState state) {
    return reservations.close(key, state.name()) == 1;
  }

  @Override
  public void move(
      final TranslationAiProvider provider,
      final LocalDate month,
      final long reserved,
      final long used) {
    usage.move(provider.name(), month, reserved, used);
  }

  @Override
  public List<TranslationCharacterRecord> characters(final LocalDate month) {
    return usage.findMonth(month).stream()
        .map(TranslationProviderEntityMapper::toTranslationCharacterRecord)
        .toList();
  }
}
