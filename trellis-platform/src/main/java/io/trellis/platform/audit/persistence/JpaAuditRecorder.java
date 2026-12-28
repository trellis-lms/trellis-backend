package io.trellis.platform.audit.persistence;

import io.trellis.common.preview.PreviewGuards;
import io.trellis.common.preview.PreviewLens;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class JpaAuditRecorder implements AuditRecorder {
  private final AuditEventRepository events;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void record(AuditEntry entry) {
    // Only the preview's own lifecycle may be audited under a lens, so it can always be ended.
    if (!entry.action().startsWith(PreviewLens.LIFECYCLE_AUDIT_PREFIX)) {
      PreviewGuards.forbidSideEffects(entry.context());
    }
    events.save(new AuditEventEntity(entry));
  }
}
