package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserDirectoryFilter;
import io.trellis.identity.application.support.AccountProtections;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.view.AccountProtection;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.application.view.AdminUserSession;
import io.trellis.identity.application.view.AdminUserSummary;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.identity.infrastructure.persistence.authorization.RoleRepository;
import io.trellis.identity.infrastructure.persistence.session.UserSessionHistoryEntity;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
  // Uncorrelated, so it runs once per statement however many rows there are. Holders are resolved
  // as
  // in RoleGrantRepository#isOnlyActiveHolder, which the refusals themselves use.
  private static final String ONLY_ADMINISTRATOR =
      """
      COALESCE(u.id = (SELECT min(g.user_id)
                         FROM role_grant g
                         JOIN role r ON r.id = g.role_id AND r.tenant_id IS NULL
                         JOIN role_permission rp ON rp.role_id = r.id AND rp.permission = :manage
                         JOIN users a ON a.id = g.user_id
                                     AND a.status = :activeStatus
                                     AND a.type = :personType
                        WHERE g.scope_type = :global
                          AND g.scope_id = :global
                          AND (g.expires_at IS NULL OR g.expires_at > :now)
                       HAVING count(DISTINCT g.user_id) = 1), FALSE) AS only_administrator
      """;
  private static final String LIST_SELECT =
      "SELECT u.*, " + ONLY_ADMINISTRATOR + " FROM users u WHERE TRUE";
  private static final String STATUS_IS = "u.status = :status";
  private static final String TYPE_IS = "u.type = :type";
  // '!' is the escape character, so a typed '%', '_' or '!' is matched literally.
  private static final char LIKE_ESCAPE = '!';
  private static final char LIKE_ANY_RUN = '%';
  private static final char LIKE_ANY_ONE = '_';
  private static final String PREFIX_MATCHES =
      "(lower(u.email) LIKE :prefix ESCAPE '!' OR lower(u.display_name) LIKE :prefix ESCAPE '!')";
  private static final String CREATED_FROM = "u.created_at >= :createdFrom";
  private static final String CREATED_TO = "u.created_at <= :createdTo";
  // Which grants make a user hold a role; the list filter and the detail must not differ.
  private static final String EFFECTIVE_GLOBAL_GRANT =
      """
      rg.scope_type = :global
      AND rg.scope_id = :global
      AND (rg.expires_at IS NULL OR rg.expires_at > :now)
      """;
  // By role id, not name: the planner only picks the (role_id, user_id) index for a value it knows.
  private static final String HOLDS_ROLE =
      """
      EXISTS (SELECT 1
                FROM role_grant rg
               WHERE rg.user_id = u.id
                 AND rg.role_id = :roleId
                 AND %s)
      """
          .formatted(EFFECTIVE_GLOBAL_GRANT);
  // The last sign-in is the newest session in the permanent history. Asking "any at or after the
  // start" and "none after the end" says the same about that newest row without aggregating, and
  // both are answered by the (user_id, created_at) index.
  private static final String SIGNED_IN =
      "EXISTS (SELECT 1 FROM user_session_history h WHERE h.user_id = u.id)";
  private static final String NEVER_SIGNED_IN = "NOT " + SIGNED_IN;
  private static final String SIGNED_IN_SINCE =
      "EXISTS (SELECT 1 FROM user_session_history h"
          + " WHERE h.user_id = u.id AND h.created_at >= :lastSignInFrom)";
  private static final String NOT_SIGNED_IN_AFTER =
      "NOT EXISTS (SELECT 1 FROM user_session_history h"
          + " WHERE h.user_id = u.id AND h.created_at > :lastSignInTo)";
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
                 AND %s) AS role_names,
             EXISTS (SELECT 1 FROM user_identity i WHERE i.user_id = u.id) AS external_identity,
             %s
        FROM users u
       WHERE u.id = :userId
      """
          .formatted(EFFECTIVE_GLOBAL_GRANT, ONLY_ADMINISTRATOR);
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

  private final BreakGlassAccounts breakGlassAccounts;
  private final AccountProtections protections;
  @PersistenceContext private EntityManager entities;
  private final CursorCodec cursors;
  private final RoleRepository roles;

  @Override
  @Transactional(readOnly = true)
  public CursorPage<AdminUserSummary> page(
      final UserDirectoryFilter filter, final Instant now, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select = select(filter, now).seek(USER_KEYSET, cursor, limit);

    administratorParameters(now).forEach(select::bind);
    final List<AdminUserSummary> rows =
        run(select, UserEntity.WITH_ADMINISTRATOR_FLAG).stream()
            .map(Object[].class::cast)
            .map(row -> toSummary((UserEntity) row[0], (Boolean) row[1]))
            .toList();
    return USER_KEYSET.page(rows, limit, user -> List.of(user.id()), cursors);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<AdminUserDetail> detail(final Long userId, final Instant now) {
    final Query query =
        entities
            .createNativeQuery(DETAIL_SELECT, UserEntity.WITH_SECURITY_SUMMARY)
            .setParameter("userId", userId);
    administratorParameters(now).forEach(query::setParameter);
    final List<?> rows = query.getResultList();
    return rows.stream().map(Object[].class::cast).findFirst().map(this::toDetail);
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

  private static FilteredSelect select(final UserDirectoryFilter filter, final Instant now) {
    final FilteredSelect select =
        FilteredSelect.from(LIST_SELECT)
            .andIfPresent(STATUS_IS, "status", filter.status(), UserStatus::name)
            .andIfPresent(TYPE_IS, "type", filter.type(), UserType::name)
            .andIfPresent(CREATED_FROM, "createdFrom", filter.createdFrom(), Timestamp::from)
            .andIfPresent(CREATED_TO, "createdTo", filter.createdTo(), Timestamp::from)
            .andIfPresent(
                SIGNED_IN_SINCE, "lastSignInFrom", filter.lastSignInFrom(), Timestamp::from)
            .andIfPresent(
                NOT_SIGNED_IN_AFTER, "lastSignInTo", filter.lastSignInTo(), Timestamp::from);

    // An end alone would also match an account that never signed in.
    if (filter.lastSignInTo() != null && filter.lastSignInFrom() == null) {
      select.and(SIGNED_IN);
    }
    if (filter.neverSignedIn()) {
      select.and(NEVER_SIGNED_IN);
    }
    if (filter.prefix() != null) {
      select.and(PREFIX_MATCHES).bind("prefix", likePrefix(filter.prefix()));
    }
    if (filter.roleId() != null) {
      select
          .and(HOLDS_ROLE)
          .bind("roleId", filter.roleId())
          .bind("global", ResourceScope.GLOBAL)
          .bind("now", now);
    }
    return select;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Long> systemRoleId(final String name) {
    return roles.systemRoleId(name);
  }

  private List<?> run(final FilteredSelect select, final String mapping) {
    final Query query = entities.createNativeQuery(select.sql(), mapping);
    select.parameters().forEach(query::setParameter);
    return query.getResultList();
  }

  private static Map<String, Object> administratorParameters(final Instant now) {
    return Map.of(
        "manage",
        IdentityPermissions.USER_MANAGE,
        "activeStatus",
        UserStatus.ACTIVE.name(),
        "personType",
        UserType.USER.name(),
        "global",
        ResourceScope.GLOBAL,
        "now",
        now);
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

  private AccountProtection protectionOf(final UserEntity user, final boolean onlyAdministrator) {
    return protections.ofAccount(UserEntities.toDomain(user), onlyAdministrator);
  }

  private AdminUserSummary toSummary(final UserEntity user, final boolean onlyAdministrator) {
    return new AdminUserSummary(
        user.getId(),
        user.getType(),
        user.getEmail(),
        user.getDisplayName(),
        user.getStatus(),
        user.getEmailVerifiedAt(),
        user.getCreatedAt(),
        protectionOf(user, onlyAdministrator));
  }

  private AdminUserDetail toDetail(final Object[] row) {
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
        roleNames == null ? List.of() : List.of(roleNames.split(ROLE_SEPARATOR)),
        breakGlassAccounts.protects(UserEntities.toDomain(user)),
        protectionOf(user, (Boolean) row[5]),
        (Boolean) row[4]);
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
