package io.trellis.platform.erasure.persistence;

import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import io.trellis.platform.erasure.SharedRecords;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Queued events, stored replies and pictures. Audit and security events are kept: ids only. */
@Repository
@RequiredArgsConstructor
class PlatformAccountEraser implements AccountDataEraser, SharedRecords {
  private final PlatformErasureRepository rows;

  @Override
  public boolean holdsData(final long userId) {
    return rows.ownsPictures(userId);
  }

  @Override
  public void erase(final ErasureSubject subject) {
    rows.deleteEventsAbout(subject.userId());
    rows.deleteStoredRepliesOf(subject.userId());
    subject.emails().forEach(rows::deleteStoredRepliesNaming);
  }

  @Override
  public void deleteEvents(final String payloadField, final Collection<String> values) {
    if (!values.isEmpty()) {
      rows.deleteEvents(payloadField, values);
    }
  }

  @Override
  public void deleteNoticeEvents(
      final String noticeKind, final String payloadField, final Collection<String> values) {
    if (!values.isEmpty()) {
      rows.deleteNoticeEvents(noticeKind, payloadField, values);
    }
  }

  @Override
  public void deleteEventsOfType(
      final String eventType, final String payloadField, final Collection<String> values) {
    if (!values.isEmpty()) {
      rows.deleteEventsOfType(eventType, payloadField, values);
    }
  }

  @Override
  public void removePictureReferences(
      final String ownerModule, final String ownerType, final Collection<Long> ownerIds) {
    if (!ownerIds.isEmpty()) {
      rows.deletePictureReferences(ownerModule, ownerType, ownerIds);
    }
  }
}
