package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.view.CaptionPolicyView;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the worker follows: the order, which sources are on and until when one rests. */
@Service
@RequiredArgsConstructor
public class GetCaptionPolicyUseCase {
  private final CaptionSourceRepository repository;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = VideoPermissions.RECORD)
  @Transactional(readOnly = true)
  @Observed(name = "video.caption.source.policy")
  public CaptionPolicyView execute(final RequestContext ctx) {
    // Read first: a change that lands in between then makes this time older than the sources, which
    // at worst asks a video once more.
    final Instant changedAt = repository.changedAt();

    return new CaptionPolicyView(
        repository.version(),
        repository.sources().stream().filter(view -> view.source().suppliesCaptions()).toList(),
        changedAt);
  }
}
