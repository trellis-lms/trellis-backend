package io.trellis.identity.application.port;

import io.trellis.common.page.CursorPage;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.application.view.AdminUserSession;
import io.trellis.identity.application.view.AdminUserSummary;
import java.time.Instant;
import java.util.Optional;

/** Read side of the administrator's user directory; every method is one statement. */
public interface UserAdminQueries {

  /** Users newest first, by id. */
  CursorPage<AdminUserSummary> page(UserDirectoryFilter filter, String after, int limit);

  /** The account with its security summary as of {@code now}, empty when there is none. */
  Optional<AdminUserDetail> detail(Long userId, Instant now);

  /** The account's sessions newest first, from the permanent history. */
  CursorPage<AdminUserSession> sessions(Long userId, String after, int limit, Instant now);

  /** Whether the history holds this session for this user; a purged live row still counts. */
  boolean sessionBelongsToUser(Long userId, Long sessionId);
}
