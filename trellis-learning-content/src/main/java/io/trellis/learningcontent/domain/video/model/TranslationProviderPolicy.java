package io.trellis.learningcontent.domain.video.model;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderChangeKind;
import io.trellis.learningcontent.domain.video.value.TranslationLimits;
import io.trellis.learningcontent.domain.video.value.TranslationProviderPolicyChange;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.util.ArrayList;
import java.util.List;

/** The providers in their order of use, and the limits on what they are asked. */
public record TranslationProviderPolicy(
    long version, List<TranslationProviderSetting> settings, TranslationLimits limits) {
  public TranslationProviderPolicy {
    settings = List.copyOf(settings);
  }

  /** What an admin changed by putting {@code next} and {@code nextLimits} in place. */
  public List<TranslationProviderPolicyChange> changesTo(
      final List<TranslationProviderSetting> next, final TranslationLimits nextLimits) {
    final List<TranslationAiProvider> before =
        settings.stream().map(TranslationProviderSetting::provider).toList();
    final List<TranslationProviderPolicyChange> changes = new ArrayList<>();

    for (int index = 0; index < next.size(); index++) {
      final TranslationProviderSetting after = next.get(index);
      final int previousIndex = before.indexOf(after.provider());
      final TranslationProviderSetting previous = settings.get(previousIndex);

      if (previous.enabled() != after.enabled()) {
        changes.add(
            new TranslationProviderPolicyChange(
                after.enabled()
                    ? TranslationProviderChangeKind.ENABLED
                    : TranslationProviderChangeKind.DISABLED,
                after.provider()));
      }
      if (!previous.model().equals(after.model())) {
        changes.add(
            new TranslationProviderPolicyChange(
                TranslationProviderChangeKind.MODEL, after.provider()));
      }
      // Moving one provider up pushes another down; only the one that rose is the admin's change.
      if (index < previousIndex) {
        changes.add(
            new TranslationProviderPolicyChange(
                TranslationProviderChangeKind.MOVED, after.provider()));
      }
    }
    if (!limits.equals(nextLimits)) {
      changes.add(new TranslationProviderPolicyChange(TranslationProviderChangeKind.LIMITS, null));
    }
    return changes;
  }
}
