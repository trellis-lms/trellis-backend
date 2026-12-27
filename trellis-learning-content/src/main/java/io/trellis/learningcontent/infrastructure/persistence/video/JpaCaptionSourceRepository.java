package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.support.CaptionSourceAvailability;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaCaptionSourceRepository implements CaptionSourceRepository {
  private final CaptionSourcePolicyJpaRepository policies;
  private final CaptionSourceSettingJpaRepository settingRows;
  private final CaptionSourceChangeJpaRepository changeRows;
  private final CaptionSourceAvailability availability;

  @Override
  public long version() {
    return policies
        .findSingleton()
        .map(CaptionSourcePolicyEntity::getVersion)
        .orElseThrow(
            () -> new IllegalStateException(LearningContentMessages.CAPTION_POLICY_MISSING));
  }

  @Override
  public Instant changedAt() {
    return policies
        .findSingleton()
        .map(CaptionSourcePolicyEntity::getUpdatedAt)
        .orElseThrow(
            () -> new IllegalStateException(LearningContentMessages.CAPTION_POLICY_MISSING));
  }

  @Override
  public void lockPolicy() {
    policies
        .lockSingleton()
        .orElseThrow(
            () -> new IllegalStateException(LearningContentMessages.CAPTION_POLICY_MISSING));
  }

  @Override
  public int dailyRequestsPerUser() {
    return policies
        .findSingleton()
        .map(CaptionSourcePolicyEntity::getDailyRequestsPerUser)
        .orElseThrow(
            () -> new IllegalStateException(LearningContentMessages.CAPTION_POLICY_MISSING));
  }

  @Override
  public void setDailyRequestsPerUser(final int requests) {
    policies.setDailyRequestsPerUser(requests);
  }

  @Override
  public List<CaptionSourceView> sources() {
    return settingRows.findInOrder().stream()
        .map(
            entity ->
                CaptionSourceEntityMapper.toCaptionSourceView(
                    entity, availability.isAvailable(entity.getSource())))
        .toList();
  }

  @Override
  public boolean advanceVersion(final long expectedVersion, final Instant at, final Long by) {
    return policies.advanceVersion(expectedVersion, at, by) == 1;
  }

  @Override
  public void replaceSettings(final List<CaptionSourceSetting> settings) {
    // Rows are written in name order, the lock order; each keeps its position from the list.
    IntStream.range(0, settings.size())
        .boxed()
        .sorted(Comparator.comparing((Integer index) -> settings.get(index).source().name()))
        .forEach(index -> replaceSetting(settings.get(index), index + 1));
  }

  @Override
  public void touch(final Instant at, final Long by) {
    policies.touch(at, by);
  }

  @Override
  public void rest(final CaptionSource source, final Instant until, final Long keyRevision) {
    settingRows.rest(
        source.name(),
        until,
        source.provider().map(CaptionProvider::name).orElse(null),
        keyRevision);
  }

  @Override
  public void clearRests(final CaptionProvider provider) {
    Arrays.stream(CaptionSource.values())
        .filter(source -> source.provider().filter(provider::equals).isPresent())
        .map(CaptionSource::name)
        .sorted()
        .forEach(settingRows::clearRest);
  }

  @Override
  public void recordChanges(
      final List<CaptionChangeView> changes, final Instant at, final Long by) {
    final long changeSetId = changeRows.nextChangeSetId();
    for (int ordinal = 0; ordinal < changes.size(); ordinal++) {
      final CaptionChangeView change = changes.get(ordinal);
      changeRows.add(
          changeSetId,
          ordinal,
          change.kind().name(),
          change.source() == null ? null : change.source().name(),
          change.provider() == null ? null : change.provider().name(),
          by,
          at);
    }
  }

  private void replaceSetting(final CaptionSourceSetting setting, final int position) {
    settingRows.replace(
        setting.source().name(),
        position,
        setting.enabled(),
        setting.dailyCostCapMicros(),
        setting.dailyCallCap());
  }
}
