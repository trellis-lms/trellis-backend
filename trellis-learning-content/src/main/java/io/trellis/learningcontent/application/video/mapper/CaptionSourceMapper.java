package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.port.CaptionChangeRecord;
import io.trellis.learningcontent.application.video.view.CaptionChangeSetView;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import io.trellis.learningcontent.domain.video.model.CaptionPolicy;
import io.trellis.learningcontent.domain.video.value.CaptionPolicyChange;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.util.List;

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

  public static CaptionChangeSetView toCaptionChangeSetView(
      final CaptionChangeRecord record, final String author) {
    return new CaptionChangeSetView(
        String.valueOf(record.changeSetId()), record.changedAt(), author, record.changes());
  }
}
