package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserDirectoryFilter;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.application.view.AdminUserSession;
import io.trellis.identity.application.view.AdminUserSummary;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.identity.infrastructure.persistence.session.UserSessionHistoryEntity;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * The administrator's user directory over native SQL (ADR 0004). The detail and the session list
 * are one statement each: the aggregates are scalar sub-selects on indexed columns, never a query
 * per row.
 */
@Repository
@RequiredArgsConstructor
public class JpaUserAdminQueries implements UserAdminQueries {
  private static final String LIST_SELECT = "SELECT u.* FROM users u WHERE TRUE";
  private static final String STATUS_IS = "u.status = :status";
  private static final String TYPE_IS = "u.type = :type";
  // '!' is the escape character, so a typed '%', '_' or '!' is matched literally.
  private static final char LIKE_ESCAPE = '!';
  private static final char LIKE_ANY_RUN = '%';
  private static final char LIKE_ANY_ONE = '_';
  private static final String PREFIX_MATCHES =
      "(lower(u.email) LIKE :prefix ESCAPE '!' OR lower(u.display_name) LIKE :prefix ESCAPE '!')";
  private static final KeysetQuery USER_KEYSET =
      KeysetQuery.descending(SortKey.of("u.id", KeyType.LONG));

  private static final String DETAIL_SELECT =
      """
      SELECT u.*,
             (SELECT max(h.created_at)
                FROM user_session_history h
               WHERE h.user_id = u.id) AS last_sign_in_at,
             (SELECT count(*)
                FROM user_session s
               WHERE s.user_id = u.id
                 AND s.revoked_at IS NULL
                 AND s.refresh_expires_at > :now) AS active_sessions,
             (SELECT string_agg(DISTINCT r.name, ',' ORDER BY r.name)
                FROM role_grant rg
                JOIN role r ON r.id = rg.role_id AND r.tenant_id IS NULL
               WHERE rg.user_id = u.id
                 AND rg.scope_type = :global
                 AND rg.scope_id = :global
                 AND (rg.expires_at IS NULL OR rg.expires_at > :now)) AS role_names
        FROM users u
       WHERE u.id = :userId
      """;
  // Role names are lower-case slugs, so a comma never occurs inside one.
  private static final String ROLE_SEPARATOR = ",";

  private static final String SESSION_SELECT =
      """
      SELECT h.*,
             COALESCE(s.revoked_at IS NULL AND s.refresh_expires_at > :now, FALSE) AS active
        FROM user_session_history h
        LEFT JOIN user_session s ON s.id = h.session_id
       WHERE TRUE
      """;
  private static final String SESSION_OF_USER = "h.user_id = :userId";
  private static final KeysetQuery SESSION_KEYSET =
      KeysetQuery.descending(SortKey.of("h.session_id", KeyType.LONG));

  private static final String SESSION_OWNERSHIP =
      """
      SELECT EXISTS (SELECT 1
                       FROM user_session_history h
                      WHERE h.session_id = :sessionId
                        AND h.user_id = :userId)
      """;

  @PersistenceContext private EntityManager entities;
  private final CursorCodec cursors;

  @Override
  @Transactional(readOnly = true)
  public CursorPage<AdminUserSummary> page(
      final UserDirectoryFilter filter, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(LIST_SELECT)
            .andIfPresent(STATUS_IS, "status", filter.status(), UserStatus::name)
            .andIfPresent(TYPE_IS, "type", filter.type(), UserType::name);
    if (filter.prefix() != null && !filter.prefix().isBlank()) {
      select.and(PREFIX_MATCHES).bind("prefix", likePrefix(filter.prefix().strip()));
    }
    select.seek(USER_KEYSET, cursor, limit);

    final List<AdminUserSummary> rows =
        run(select, UserEntity.class).stream()
            .map(UserEntity.class::cast)
            .map(JpaUserAdminQueries::toSummary)
            .toList();
    return USER_KEYSET.page(rows, limit, user -> List.of(user.id()), cursors);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<AdminUserDetail> detail(final Long userId, final Instant now) {
    final Query query =
        entities
            .createNativeQuery(DETAIL_SELECT, UserEntity.WITH_SECURITY_SUMMARY)
            .setParameter("userId", userId)
            .setParameter("now", now)
            .setParameter("global", ResourceScope.GLOBAL);
    final List<?> rows = query.getResultList();
    return rows.stream().map(Object[].class::cast).findFirst().map(JpaUserAdminQueries::toDetail);
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<AdminUserSession> sessions(
      final Long userId, final String after, final int limit, final Instant now) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SESSION_SELECT)
            .and(SESSION_OF_USER)
            .bind("userId", userId)
            .bind("now", now)
            .seek(SESSION_KEYSET, cursor, limit);

    final List<?> results = run(select, UserSessionHistoryEntity.WITH_ACTIVITY);
    final List<AdminUserSession> rows =
        results.stream().map(Object[].class::cast).map(JpaUserAdminQueries::toSession).toList();
    return SESSION_KEYSET.page(rows, limit, session -> List.of(session.id()), cursors);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean sessionBelongsToUser(final Long userId, final Long sessionId) {
    return (Boolean)
        entities
            .createNativeQuery(SESSION_OWNERSHIP, Boolean.class)
            .setParameter("userId", userId)
            .setParameter("sessionId", sessionId)
            .getSingleResult();
  }

  private List<?> run(final FilteredSelect select, final Class<?> resultClass) {
    final Query query = entities.createNativeQuery(select.sql(), resultClass);
    select.parameters().forEach(query::setParameter);
    return query.getResultList();
  }

  private List<?> run(final FilteredSelect select, final String mapping) {
    final Query query = entities.createNativeQuery(select.sql(), mapping);
    select.parameters().forEach(query::setParameter);
    return query.getResultList();
  }

  private static String likePrefix(final String typed) {
    final StringBuilder pattern = new StringBuilder();
    for (final char character : typed.toLowerCase(Locale.ROOT).toCharArray()) {
      if (character == LIKE_ESCAPE || character == LIKE_ANY_RUN || character == LIKE_ANY_ONE) {
        pattern.append(LIKE_ESCAPE);
      }
      pattern.append(character);
    }
    return pattern.append(LIKE_ANY_RUN).toString();
  }

  private static AdminUserSummary toSummary(final UserEntity user) {
    return new AdminUserSummary(
        user.getId(),
        user.getType(),
        user.getEmail(),
        user.getDisplayName(),
        user.getStatus(),
        user.getEmailVerifiedAt(),
        user.getCreatedAt());
  }

  private static AdminUserDetail toDetail(final Object[] row) {
    final UserEntity user = (UserEntity) row[0];
    final String roleNames = (String) row[3];
    return new AdminUserDetail(
        user.getId(),
        user.getType(),
        user.getEmail(),
        user.getDisplayName(),
        user.getStatus(),
        user.getEmailVerifiedAt(),
        user.getCreatedAt(),
        user.getUpdatedAt(),
        (Instant) row[1],
        (Long) row[2],
        roleNames == null ? List.of() : List.of(roleNames.split(ROLE_SEPARATOR)));
  }

  private static AdminUserSession toSession(final Object[] row) {
    final UserSessionHistoryEntity history = (UserSessionHistoryEntity) row[0];
    return new AdminUserSession(
        history.getSessionId(),
        history.getCreatedAt(),
        history.getEndedAt(),
        history.getEndReason(),
        (Boolean) row[1],
        history.getClientIp() == null ? null : history.getClientIp().getHostAddress(),
        history.getUserAgent());
  }
}
