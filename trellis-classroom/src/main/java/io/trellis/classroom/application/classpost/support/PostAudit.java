package io.trellis.classroom.application.classpost.support;

import io.trellis.classroom.domain.classpost.model.ClassPost;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Audit rows the annotation cannot express: one for each post of a create, and none for a command
 * that changed nothing. Ids only, never the text.
 */
@Service
@RequiredArgsConstructor
public class PostAudit {
  private final AuditRecorder auditRecorder;

  public void record(
      final RequestContext ctx, final String action, final ClassPost post, final Instant now) {
    auditRecorder.record(
        new AuditEntry(now, ctx, action, ClassPost.AGGREGATE_TYPE, post.id().toString()));
  }
}
