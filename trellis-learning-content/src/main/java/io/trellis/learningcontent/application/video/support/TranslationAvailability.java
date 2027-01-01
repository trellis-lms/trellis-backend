package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRecord;
import io.trellis.learningcontent.application.video.port.TranslationCharacterRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Which providers the worker can use now: turned on, with a key no provider has refused, and under
 * its monthly character limit where it has one.
 */
@Component
@RequiredArgsConstructor
public class TranslationAvailability {
  private final TranslationProviderRepository repository;
  private final TranslationProviderKeyRepository keys;
  private final TranslationCharacterRepository characterUsage;
  private final Clock clock;

  public record Usable(TranslationProviderSetting setting, TranslationProviderKeyRecord key) {}

  /** In the order they are asked. */
  public List<Usable> usable() {
    final Map<TranslationAiProvider, TranslationProviderKeyRecord> saved =
        keys.all().stream()
            .filter(key -> key.rejectedAt() == null)
            .collect(Collectors.toMap(TranslationProviderKeyRecord::provider, Function.identity()));
    final Map<TranslationAiProvider, TranslationCharacterRecord> used =
        characterUsage.characters(TranslationMonth.of(clock.instant())).stream()
            .collect(Collectors.toMap(TranslationCharacterRecord::provider, Function.identity()));
    return repository.settings().stream()
        .filter(setting -> setting.enabled() && saved.containsKey(setting.provider()))
        .filter(setting -> hasRoom(setting, used.get(setting.provider())))
        .map(setting -> new Usable(setting, saved.get(setting.provider())))
        .toList();
  }

  private static boolean hasRoom(
      final TranslationProviderSetting setting, final TranslationCharacterRecord used) {
    return setting.monthlyCharLimit() == null
        || (used == null ? 0 : used.used() + used.reserved()) < setting.monthlyCharLimit();
  }

  public boolean isAvailable() {
    return !usable().isEmpty();
  }
}
