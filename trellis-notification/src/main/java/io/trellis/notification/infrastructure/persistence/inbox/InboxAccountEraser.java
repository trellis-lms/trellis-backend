package io.trellis.notification.infrastructure.persistence.inbox;

import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The person's own notices go. Announcements they wrote stay under their account. */
@Repository
@RequiredArgsConstructor
class InboxAccountEraser implements AccountDataEraser {
  private final InboxErasureRepository rows;

  @Override
  public boolean holdsData(final long userId) {
    return rows.wroteNotifications(userId);
  }

  @Override
  public void erase(final ErasureSubject subject) {
    rows.deleteOwn(subject.userId());
  }
}
