package io.trellis.platform.security.audit;

import io.trellis.common.page.CursorPage;

/** Read side of the security-event table; {@link SecurityEventRecorder} is its only writer. */
public interface SecurityEventStore {
  CursorPage<SecurityEventRecord> page(SecurityEventFilter filter, String after, int limit);
}
