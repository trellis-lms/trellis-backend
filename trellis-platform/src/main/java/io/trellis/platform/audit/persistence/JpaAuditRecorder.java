package io.trellis.platform.audit.persistence;

import io.trellis.platform.aspect.audit.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.*;

@RequiredArgsConstructor
public class JpaAuditRecorder implements AuditRecorder {
  private final AuditEventRepository events;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void record(AuditEntry entry) {
    events.save(new AuditEventEntity(entry));
  }
}
