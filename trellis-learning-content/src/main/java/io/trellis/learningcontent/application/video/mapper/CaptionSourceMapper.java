package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.port.CaptionAccountUsageRecord;
import io.trellis.learningcontent.application.video.port.CaptionChangeRecord;
import io.trellis.learningcontent.application.video.port.CaptionSourceTotalsRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRecord;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
import io.trellis.learningcontent.application.video.view.CaptionChangeSetView;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionPeriodTotalsView;
import io.trellis.learningcontent.application.video.view.CaptionProviderKeyView;
import io.trellis.learningcontent.application.video.view.CaptionProviderUsageView;
import io.trellis.learningcontent.application.video.view.CaptionSourceActivityView;
import io.trellis.learningcontent.application.video.view.CaptionSourcePeriodsView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import io.trellis.learningcontent.application.video.view.CaptionUsageDayView;
import io.trellis.learningcontent.domain.video.model.CaptionPolicy;
import io.trellis.learningcontent.domain.video.value.CaptionPolicyChange;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class CaptionSourceMapper {
  private CaptionSourceMapper() {}

  public static CaptionPolicy toCaptionPolicy(
      final long version, final List<CaptionSourceView> sources, final int dailyRequestsPerUser) {
    return new CaptionPolicy(
        version,
        sources.stream()
            .map(
                view ->
                    new CaptionSourceSetting(
                        view.source(),
                        view.enabled(),
                        view.dailyCostCapMicros(),
                        view.dailyCallCap()))
            .toList(),
        dailyRequestsPerUser);
  }

  public static CaptionChangeView toCaptionChangeView(final CaptionPolicyChange change) {
    return new CaptionChangeView(change.kind(), change.source(), null);
  }

  /** {@code record} is null while the provider has no key. */
  public static CaptionProviderKeyView toCaptionProviderKeyView(
      final CaptionProvider provider,
      final ProviderKeyRecord record,
      final Map<Long, String> savers) {
    if (record == null) {
      return new CaptionProviderKeyView(provider, null, null, null, false);
    }
    return new CaptionProviderKeyView(
        provider,
        record.lastFour(),
        record.savedBy() == null ? null : savers.get(record.savedBy()),
        record.savedAt(),
        record.rejectedAt() != null);
  }

  /** {@code record} is null when the source was not called. */
  public static CaptionSourceActivityView toCaptionSourceActivityView(
      final CaptionSource source, final CaptionUsageRecord record) {
    if (record == null) {
      return new CaptionSourceActivityView(source, 0, 0, 0, 0);
    }
    return new CaptionSourceActivityView(
        source, record.calls(), record.settled(), record.successes(), record.costMicros());
  }

  /** {@code record} is null when the source was not called in the longer period. */
  public static CaptionSourcePeriodsView toCaptionSourcePeriodsView(
      final CaptionSource source, final CaptionSourceTotalsRecord record) {
    if (record == null) {
      final CaptionPeriodTotalsView none = new CaptionPeriodTotalsView(0, 0, 0);
      return new CaptionSourcePeriodsView(source, none, none);
    }
    return new CaptionSourcePeriodsView(
        source,
        new CaptionPeriodTotalsView(
            record.recentCalls(), record.recentSuccesses(), record.recentCostMicros()),
        new CaptionPeriodTotalsView(record.calls(), record.successes(), record.costMicros()));
  }

  /** One entry per account and day from {@code from} to {@code to}, days without a call as zero. */
  public static List<CaptionProviderUsageView> toCaptionProviderUsageViews(
      final List<CaptionAccountUsageRecord> records, final LocalDate from, final LocalDate to) {
    return Arrays.stream(CaptionProvider.values())
        .map(
            provider ->
                new CaptionProviderUsageView(
                    provider,
                    from.datesUntil(to.plusDays(1))
                        .map(day -> toCaptionUsageDayView(records, provider, day))
                        .toList()))
        .toList();
  }

  private static CaptionUsageDayView toCaptionUsageDayView(
      final List<CaptionAccountUsageRecord> records,
      final CaptionProvider provider,
      final LocalDate day) {
    return records.stream()
        .filter(record -> record.provider() == provider && record.day().equals(day))
        .findFirst()
        .map(
            record ->
                new CaptionUsageDayView(
                    day, record.calls(), record.settled(), record.successes(), record.costMicros()))
        .orElseGet(() -> new CaptionUsageDayView(day, 0, 0, 0, 0));
  }

  public static CaptionChangeSetView toCaptionChangeSetView(
      final CaptionChangeRecord record, final String author) {
    return new CaptionChangeSetView(
        String.valueOf(record.changeSetId()), record.changedAt(), author, record.changes());
  }
}
