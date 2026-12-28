package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.port.ProviderKeyRepository;
import java.util.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportCaptionStatusUseCase {
  private final CaptionSourceRepository sources;
  private final ProviderKeyRepository providerKeys;
  private final ValidationPipeline<ReportCaptionStatusCommand> validationPipeline;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = VideoPermissions.RECORD)
  @Transactional
  @Observed(name = "video.caption.source.status")
  public void execute(final RequestContext ctx, final ReportCaptionStatusCommand command) {
    validationPipeline.validate(ctx, command);

    // The policy lock keeps a key from being replaced between the revision check and the rest.
    sources.lockPolicy();
    command.rejectedKeys().stream()
        .sorted(Comparator.comparing(key -> key.provider().name()))
        .forEach(
            key -> providerKeys.markRejected(key.provider(), key.revision(), ctx.requestTime()));
    command.rests().stream()
        .sorted(Comparator.comparing(rest -> rest.source().name()))
        .forEach(rest -> sources.rest(rest.source(), rest.until(), rest.keyRevision()));
  }
}
