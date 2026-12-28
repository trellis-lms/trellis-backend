package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.dto.CaptionChangeKind;
import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import io.trellis.learningcontent.application.video.support.CaptionSourcesReader;
import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Removing a key that is not there changes and records nothing. */
@Service
@RequiredArgsConstructor
public class RemoveProviderKeyUseCase {
  public static final String AUDIT_ACTION = "caption-source.key-removed";

  private final ProviderKeyRepository providerKeys;
  private final CaptionSourceRepository repository;
  private final CaptionSourcesReader reader;
  private final AuditRecorder auditRecorder;

  @SecurityAudited(value = SecurityAction.CAPTION_SOURCE_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = CaptionSourcePermissions.MANAGE_KEYS)
  @Transactional
  @Observed(name = "video.caption.source.key.remove")
  public CaptionSourcesView execute(final RequestContext ctx, final CaptionProvider provider) {
    // The policy row before the key row, the order every writer takes.
    repository.lockPolicy();
    if (providerKeys.remove(provider)) {
      final Instant now = ctx.requestTime();
      final Long author = ActorIds.userIdOf(ctx.actor()).orElse(null);
      repository.touch(now, author);
      repository.clearRests(provider);
      repository.recordChanges(
          List.of(new CaptionChangeView(CaptionChangeKind.KEY_REMOVED, null, provider)),
          now,
          author);
      auditRecorder.record(
          new AuditEntry(
              now, ctx, AUDIT_ACTION, SaveProviderKeyUseCase.AGGREGATE_TYPE, provider.name()));
    }
    return reader.current();
  }
}
