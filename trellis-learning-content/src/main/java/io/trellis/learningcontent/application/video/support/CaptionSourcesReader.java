package io.trellis.learningcontent.application.video.support;

import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.mapper.CaptionSourceMapper;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.port.CaptionSourceTotalsRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRepository;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import io.trellis.learningcontent.application.video.view.CaptionSourceActivityView;
import io.trellis.learningcontent.application.video.view.CaptionSourcePeriodsView;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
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
  private static final int SHORT_PERIOD_DAYS = 7;
  private static final int LONG_PERIOD_DAYS = 30;

  private final CaptionSourceRepository repository;
  private final ProviderKeyRepository providerKeys;
  private final UserDisplayNames names;
  private final CaptionUsageRepository usage;
  private final Clock clock;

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
    final LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);

    return new CaptionSourcesView(
        repository.version(),
        repository.sources(),
        Arrays.stream(CaptionProvider.values())
            .map(
                provider ->
                    CaptionSourceMapper.toCaptionProviderKeyView(
                        provider, keys.get(provider), savers))
            .toList(),
        activity(today),
        today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
        periods(today),
        repository.dailyRequestsPerUser());
  }

  private List<CaptionSourceActivityView> activity(final LocalDate today) {
    final Map<CaptionSource, CaptionUsageRecord> used =
        usage.between(today, today).stream()
            .collect(Collectors.toMap(CaptionUsageRecord::source, Function.identity()));
    return Arrays.stream(CaptionSource.values())
        .map(source -> CaptionSourceMapper.toCaptionSourceActivityView(source, used.get(source)))
        .toList();
  }

  private List<CaptionSourcePeriodsView> periods(final LocalDate today) {
    final Map<CaptionSource, CaptionSourceTotalsRecord> totals =
        usage
            .totals(
                today.minusDays(LONG_PERIOD_DAYS - 1L),
                today.minusDays(SHORT_PERIOD_DAYS - 1L),
                today)
            .stream()
            .collect(Collectors.toMap(CaptionSourceTotalsRecord::source, Function.identity()));
    return Arrays.stream(CaptionSource.values())
        .map(source -> CaptionSourceMapper.toCaptionSourcePeriodsView(source, totals.get(source)))
        .toList();
  }
}
