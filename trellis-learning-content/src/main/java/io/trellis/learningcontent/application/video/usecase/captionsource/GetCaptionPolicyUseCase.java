package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.support.CaptionSourcesReader;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the worker follows: the order, which sources are on and until when one rests. */
@Service
@RequiredArgsConstructor
public class GetCaptionPolicyUseCase {
  private final CaptionSourcesReader reader;

  @RequiresPermission(anyOf = VideoPermissions.RECORD)
  @Transactional(readOnly = true)
  @Observed(name = "video.caption.source.policy")
  public CaptionSourcesView execute(final RequestContext ctx) {
    return reader.current();
  }
}
