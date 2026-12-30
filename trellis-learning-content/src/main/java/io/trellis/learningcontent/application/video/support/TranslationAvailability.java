package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Which providers the worker can use now: turned on, with a key no provider has refused. */
@Component
@RequiredArgsConstructor
public class TranslationAvailability {
  private final TranslationProviderRepository repository;
  private final TranslationProviderKeyRepository keys;

  public record Usable(TranslationProviderSetting setting, TranslationProviderKeyRecord key) {}

  /** In the order they are asked. */
  public List<Usable> usable() {
    final Map<TranslationAiProvider, TranslationProviderKeyRecord> saved =
        keys.all().stream()
            .filter(key -> key.rejectedAt() == null)
            .collect(Collectors.toMap(TranslationProviderKeyRecord::provider, Function.identity()));
    return repository.settings().stream()
        .filter(setting -> setting.enabled() && saved.containsKey(setting.provider()))
        .map(setting -> new Usable(setting, saved.get(setting.provider())))
        .toList();
  }

  public boolean isAvailable() {
    return !usable().isEmpty();
  }
}
