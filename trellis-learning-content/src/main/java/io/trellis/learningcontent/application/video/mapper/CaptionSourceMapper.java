package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.application.video.port.CaptionChangeRecord;
import io.trellis.learningcontent.application.video.port.ProviderKeyRecord;
import io.trellis.learningcontent.application.video.view.CaptionChangeSetView;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionProviderKeyView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import io.trellis.learningcontent.domain.video.model.CaptionPolicy;
import io.trellis.learningcontent.domain.video.value.CaptionPolicyChange;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.util.List;
import java.util.Map;

public final class CaptionSourceMapper {
  private CaptionSourceMapper() {}

  public static CaptionPolicy toCaptionPolicy(
      final long version, final List<CaptionSourceView> sources) {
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
            .toList());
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

  public static CaptionChangeSetView toCaptionChangeSetView(
      final CaptionChangeRecord record, final String author) {
    return new CaptionChangeSetView(
        String.valueOf(record.changeSetId()), record.changedAt(), author, record.changes());
  }
}
