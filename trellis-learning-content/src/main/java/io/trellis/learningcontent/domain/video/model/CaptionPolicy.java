package io.trellis.learningcontent.domain.video.model;

import io.trellis.learningcontent.api.dto.CaptionChangeKind;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.domain.video.value.CaptionPolicyChange;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The sources in their order of use, and how many new transcripts one person may ask a day. */
public record CaptionPolicy(
    long version, List<CaptionSourceSetting> settings, int dailyRequestsPerUser) {
  public CaptionPolicy {
    settings = List.copyOf(settings);
  }

  /** What an admin changed by putting {@code next} and {@code nextRequests} in place. */
  public List<CaptionPolicyChange> changesTo(
      final List<CaptionSourceSetting> next, final int nextRequests) {
    final List<CaptionSource> before = settings.stream().map(CaptionSourceSetting::source).toList();
    final List<CaptionPolicyChange> changes = new ArrayList<>();

    for (int index = 0; index < next.size(); index++) {
      final CaptionSourceSetting after = next.get(index);
      final int previousIndex = before.indexOf(after.source());
      final CaptionSourceSetting previous = settings.get(previousIndex);

      if (previous.enabled() != after.enabled()) {
        changes.add(
            new CaptionPolicyChange(
                after.enabled() ? CaptionChangeKind.ENABLED : CaptionChangeKind.DISABLED,
                after.source()));
      }
      if (!Objects.equals(previous.dailyCallCap(), after.dailyCallCap())
          || !Objects.equals(previous.dailyCostCapMicros(), after.dailyCostCapMicros())) {
        changes.add(new CaptionPolicyChange(CaptionChangeKind.LIMITED, after.source()));
      }
      // Moving one source up pushes another down; only the one that rose is the admin's change.
      if (index < previousIndex) {
        changes.add(new CaptionPolicyChange(CaptionChangeKind.MOVED, after.source()));
      }
    }
    if (nextRequests != dailyRequestsPerUser) {
      changes.add(new CaptionPolicyChange(CaptionChangeKind.REQUEST_LIMIT, null));
    }
    return changes;
  }
}
