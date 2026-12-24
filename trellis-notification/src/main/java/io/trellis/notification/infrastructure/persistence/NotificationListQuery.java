package io.trellis.notification.infrastructure.persistence;

import io.trellis.notification.api.dto.NotificationAudience;
import io.trellis.notification.api.dto.NotificationSeverity;
import io.trellis.notification.api.dto.NotificationStatus;
import io.trellis.notification.application.port.NotificationFilter;
import io.trellis.notification.application.port.NotificationSearch;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import java.sql.Timestamp;

/**
 * Which notifications the list may return: who may see a row, then the client's filters (see {@link
 * NotificationFilter}).
 */
final class NotificationListQuery {
  private static final String SELECT = "SELECT n.* FROM notification n WHERE TRUE";
  private static final String PUBLISHED_TO_CALLER =
      "(n.status IN (:visibleStatuses) AND n.audience IN (:visibleAudiences))";
  private static final String PUBLISHED_TO_CALLER_OR_OWN =
      "(" + PUBLISHED_TO_CALLER + " OR n.author_id = :ownerId)";
  private static final String HAS_AUDIENCE = "n.audience = :audience";
  private static final String TITLE_CONTAINS = "n.title ILIKE :titlePattern ESCAPE '\\'";

  private static final String HAS_STATUS = "n.status = :status";
  private static final String HAS_SEVERITY = "n.severity = :severity";
  private static final String CREATED_FROM = "n.created_at >= :createdFrom";
  private static final String CREATED_TO = "n.created_at <= :createdTo";
  private static final String PUBLISHED_FROM = "n.published_at >= :publishedFrom";
  private static final String PUBLISHED_TO = "n.published_at <= :publishedTo";

  private NotificationListQuery() {}

  static FilteredSelect of(final NotificationFilter filter) {
    final FilteredSelect select = FilteredSelect.from(SELECT);
    if (!filter.unrestricted()) {
      restrictToVisible(select, filter);
    }
    final NotificationSearch search = filter.search();
    return select
        .andIfPresent(HAS_AUDIENCE, "audience", search.audience(), NotificationAudience::name)
        .andIfPresent(
            TITLE_CONTAINS, "titlePattern", search.titleContains(), JdbcSupport::containsPattern)
        .andIfPresent(HAS_STATUS, "status", search.status(), NotificationStatus::name)
        .andIfPresent(HAS_SEVERITY, "severity", search.severity(), NotificationSeverity::name)
        .andIfPresent(CREATED_FROM, "createdFrom", search.createdFrom(), Timestamp::from)
        .andIfPresent(CREATED_TO, "createdTo", search.createdTo(), Timestamp::from)
        .andIfPresent(PUBLISHED_FROM, "publishedFrom", search.publishedFrom(), Timestamp::from)
        .andIfPresent(PUBLISHED_TO, "publishedTo", search.publishedTo(), Timestamp::from);
  }

  private static void restrictToVisible(
      final FilteredSelect select, final NotificationFilter filter) {
    select
        .bind(
            "visibleStatuses",
            filter.visibleStatuses().stream().map(NotificationStatus::name).toList())
        .bind(
            "visibleAudiences",
            filter.visibleAudiences().stream().map(NotificationAudience::name).toList());

    if (filter.ownerId() == null) {
      select.and(PUBLISHED_TO_CALLER);
    } else {
      select.and(PUBLISHED_TO_CALLER_OR_OWN).bind("ownerId", filter.ownerId());
    }
  }
}
