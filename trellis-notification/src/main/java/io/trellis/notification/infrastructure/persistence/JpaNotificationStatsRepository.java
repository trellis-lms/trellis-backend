package io.trellis.notification.infrastructure.persistence;

import io.trellis.notification.application.port.NotificationStatsRepository;
import io.trellis.notification.application.view.NotificationStatsView;
import io.trellis.notification.infrastructure.persistence.entity.NotificationStatsEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The {@code notification_stats} projection. */
@Repository
@RequiredArgsConstructor
class JpaNotificationStatsRepository implements NotificationStatsRepository {
  /** Generated IDs are positive; zero starts a projection rebuild. */
  private static final long BEFORE_FIRST = 0L;

  private final NotificationStatsJpaRepository stats;

  @Override
  public Map<String, NotificationStatsView> findByCodes(final Collection<String> codes) {
    if (codes.isEmpty()) {
      return Map.of();
    }
    return stats.findByCodes(List.copyOf(codes)).stream()
        .map(JpaNotificationStatsRepository::toView)
        .collect(Collectors.toMap(NotificationStatsView::notificationCode, Function.identity()));
  }

  @Override
  public void recordPublished(final String code, final Instant publishedAt) {
    stats.recordPublished(code, publishedAt);
  }

  @Override
  public long rebuildFromNotifications(final int batchSize) {
    long processed = 0;
    long after = BEFORE_FIRST;
    while (true) {
      final List<Long> ids = stats.rebuildBatch(after, batchSize);
      if (ids.isEmpty()) {
        return processed;
      }
      processed += ids.size();
      after = ids.getLast();
    }
  }

  private static NotificationStatsView toView(final NotificationStatsEntity row) {
    return new NotificationStatsView(
        row.getNotificationCode(),
        row.getPublishCount(),
        row.getFirstPublishedAt(),
        row.getLastPublishedAt());
  }
}
