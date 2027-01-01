package io.trellis.platform.erasure;

import java.util.Collection;

/**
 * Platform rows that only a module can tell are about a person, because they point at that module's
 * own ids. Call these in your transaction.
 */
public interface SharedRecords {
  /** Removes queued events whose payload field holds one of these values. */
  void deleteEvents(String payloadField, Collection<String> values);

  /** As {@link #deleteEvents}, only for notices of this kind. */
  void deleteNoticeEvents(String noticeKind, String payloadField, Collection<String> values);

  /** As {@link #deleteEvents}, only for events of this type. */
  void deleteEventsOfType(String eventType, String payloadField, Collection<String> values);

  /** Drops the picture references of these owners; unused pictures are purged later. */
  void removePictureReferences(String ownerModule, String ownerType, Collection<Long> ownerIds);
}
