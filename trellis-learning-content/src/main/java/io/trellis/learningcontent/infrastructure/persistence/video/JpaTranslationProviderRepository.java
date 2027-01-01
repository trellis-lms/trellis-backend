package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeView;
import io.trellis.learningcontent.domain.video.value.TranslationLimits;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaTranslationProviderRepository implements TranslationProviderRepository {
  private final TranslationProviderPolicyJpaRepository policy;
  private final TranslationProviderSettingJpaRepository settings;
  private final TranslationProviderChangeJpaRepository changes;

  @Override
  public long version() {
    return singleton().getVersion();
  }

  @Override
  public void lockPolicy() {
    policy.lockSingleton();
  }

  @Override
  public TranslationLimits limits() {
    return TranslationProviderEntityMapper.toTranslationLimits(singleton());
  }

  @Override
  public void setLimits(final TranslationLimits limits) {
    policy.setLimits(
        limits.dailyRequestsPerUser(), limits.dailyRequestsTotal(), limits.maxTranscriptChars());
  }

  @Override
  public TranslationRouting routing() {
    return TranslationProviderEntityMapper.toTranslationRouting(singleton());
  }

  @Override
  public void setRouting(final TranslationRouting routing) {
    policy.setRouting(
        routing.onDevice().name(),
        routing.otherBrowsers().name(),
        routing.shareBrowserTranslations());
  }

  @Override
  public List<TranslationProviderSetting> settings() {
    return settings.findOrdered().stream()
        .map(TranslationProviderEntityMapper::toTranslationProviderSetting)
        .toList();
  }

  @Override
  public boolean advanceVersion(final long expectedVersion, final Instant at, final Long by) {
    return policy.advanceVersion(expectedVersion, at, by) > 0;
  }

  @Override
  public void replaceSettings(final List<TranslationProviderSetting> next) {
    // Positions are unique but checked at commit, so rows can swap places one by one.
    for (int index = 0; index < next.size(); index++) {
      final TranslationProviderSetting setting = next.get(index);
      settings.update(
          setting.provider().name(),
          index + 1,
          setting.enabled(),
          setting.model(),
          setting.monthlyCharLimit());
    }
  }

  @Override
  public void touch(final Instant at, final Long by) {
    policy.touch(at, by);
  }

  @Override
  public void recordChanges(
      final List<TranslationProviderChangeView> entries, final Instant at, final Long by) {
    final long changeSetId = changes.nextChangeSetId();
    for (int ordinal = 0; ordinal < entries.size(); ordinal++) {
      final TranslationProviderChangeView entry = entries.get(ordinal);
      changes.add(
          changeSetId,
          ordinal,
          entry.kind().name(),
          entry.provider() == null ? null : entry.provider().name(),
          by,
          at);
    }
  }

  private TranslationProviderPolicyEntity singleton() {
    return policy
        .findSingleton()
        .orElseThrow(
            () -> new IllegalStateException(LearningContentMessages.TRANSLATION_POLICY_MISSING));
  }
}
