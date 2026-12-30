package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.port.TranslationTokenRecord;
import io.trellis.learningcontent.application.video.port.TranslationUsageRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaTranslationUsageRepository implements TranslationUsageRepository {
  private final TranslationRequestUsageJpaRepository people;
  private final TranslationPlatformUsageJpaRepository platform;
  private final TranslationTokenUsageJpaRepository tokens;

  @Override
  public boolean chargePerson(final long userId, final LocalDate day) {
    people.openDay(userId, day);
    return people.charge(userId, day) == 1;
  }

  @Override
  public boolean chargePlatform(final LocalDate day) {
    platform.openDay(day);
    return platform.charge(day) == 1;
  }

  @Override
  public int platformRequests(final LocalDate day) {
    return platform.findDay(day).map(TranslationPlatformUsageEntity::getRequests).orElse(0);
  }

  @Override
  public void addTokens(
      final TranslationAiProvider provider,
      final LocalDate day,
      final long input,
      final long output) {
    tokens.add(provider.name(), day, input, output);
  }

  @Override
  public List<TranslationTokenRecord> tokens(final LocalDate day) {
    return tokens.findDay(day).stream()
        .map(TranslationProviderEntityMapper::toTranslationTokenRecord)
        .toList();
  }
}
