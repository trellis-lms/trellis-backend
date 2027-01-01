package io.trellis.learningcontent.application.video.support;

import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.mapper.TranslationProviderMapper;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRecord;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.port.TranslationTokenRecord;
import io.trellis.learningcontent.application.video.port.TranslationUsageRepository;
import io.trellis.learningcontent.application.video.view.TranslationProvidersView;
import io.trellis.learningcontent.domain.video.value.TranslationLimits;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The admin's screen as it stands now. */
@Component
@RequiredArgsConstructor
public class TranslationProvidersReader {
  private final TranslationProviderRepository repository;
  private final TranslationProviderKeyRepository providerKeys;
  private final TranslationAvailability availability;
  private final TranslationUsageRepository usage;
  private final TranslationCharacterRepository characterUsage;
  private final UserDisplayNames names;
  private final Clock clock;

  public TranslationProvidersView current() {
    final Map<TranslationAiProvider, TranslationProviderKeyRecord> keys =
        providerKeys.all().stream()
            .collect(Collectors.toMap(TranslationProviderKeyRecord::provider, Function.identity()));
    final Map<Long, String> savers =
        names.namesOf(
            keys.values().stream()
                .map(TranslationProviderKeyRecord::savedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
    final LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
    final Map<TranslationAiProvider, TranslationTokenRecord> tokens =
        usage.tokens(today).stream()
            .collect(Collectors.toMap(TranslationTokenRecord::provider, Function.identity()));
    final TranslationLimits limits = repository.limits();
    final Map<TranslationAiProvider, TranslationCharacterRecord> characters =
        characterUsage.characters(TranslationMonth.of(clock.instant())).stream()
            .collect(Collectors.toMap(TranslationCharacterRecord::provider, Function.identity()));

    return new TranslationProvidersView(
        repository.version(),
        repository.settings().stream()
            .map(
                setting ->
                    TranslationProviderMapper.toTranslationProviderView(
                        setting,
                        keys.get(setting.provider()),
                        savers,
                        tokens.get(setting.provider()),
                        characters.get(setting.provider())))
            .toList(),
        limits.dailyRequestsPerUser(),
        limits.dailyRequestsTotal(),
        limits.maxTranscriptChars(),
        usage.platformRequests(today),
        availability.isAvailable(),
        repository.routing());
  }
}
