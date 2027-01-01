package io.trellis.classroom.infrastructure.persistence;

import io.trellis.notification.api.InboxItems;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import io.trellis.platform.erasure.SharedRecords;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** A student leaves their classes; a teacher's classes are archived, with their posts kept. */
@Repository
@RequiredArgsConstructor
class ClassroomAccountEraser implements AccountDataEraser {
  private static final String DEDUPE_KEY_FIELD = "dedupeKey";

  private final ClassroomErasureRepository rows;
  private final InboxItems inbox;
  private final SharedRecords shared;

  @Override
  public boolean holdsData(final long userId) {
    return rows.holdsData(userId);
  }

  @Override
  public void erase(final ErasureSubject subject) {
    final long userId = subject.userId();
    final List<String> invites = rows.acceptedInviteIds(userId);

    // The teacher's notice of a join carries the student's name.
    shared.deleteNoticeEvents(InboxItemKind.STUDENT_JOINED.name(), DEDUPE_KEY_FIELD, invites);
    if (!invites.isEmpty()) {
      inbox.renameByKeys(InboxItemKind.STUDENT_JOINED, invites, ErasureSubject.DELETED_NAME);
    }

    rows.endStays(userId, subject.now());
    rows.revokeInvites(userId, subject.now());
    rows.archiveClasses(userId, subject.now());
  }
}
