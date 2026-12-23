package io.trellis.learningcontent.application.video.support;

import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.application.video.mapper.CaptionSourceMapper;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The admin's screen as it stands now. */
@Component
@RequiredArgsConstructor
public class CaptionSourcesReader {
  private final CaptionSourceRepository repository;
  private final ProviderKeyRepository providerKeys;
  private final UserDisplayNames names;

  public CaptionSourcesView current() {
    final Map<CaptionProvider, ProviderKeyRecord> keys =
        providerKeys.all().stream()
            .collect(Collectors.toMap(ProviderKeyRecord::provider, Function.identity()));
    final Map<Long, String> savers =
        names.namesOf(
            keys.values().stream()
                .map(ProviderKeyRecord::savedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

    return new CaptionSourcesView(
        repository.version(),
        repository.sources(),
        Arrays.stream(CaptionProvider.values())
            .map(
                provider ->
                    CaptionSourceMapper.toCaptionProviderKeyView(
                        provider, keys.get(provider), savers))
            .toList());
  }
}
