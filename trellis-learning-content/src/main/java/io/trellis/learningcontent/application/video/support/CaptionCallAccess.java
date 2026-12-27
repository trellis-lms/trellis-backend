package io.trellis.learningcontent.application.video.support;

import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.VideoPermissions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Which worker may spend under a source's caps: the sorting worker on the availability check, the
 * transcript worker on captions, and neither on the other's.
 */
@Component
@RequiredArgsConstructor
public class CaptionCallAccess {
  private static final PermissionRequirement CAPTIONS =
      PermissionRequirement.anyOf(VideoPermissions.RECORD);
  private static final PermissionRequirement AVAILABILITY =
      PermissionRequirement.anyOf(PublicVideoPermissions.CLASSIFY);

  private final AuthorizationService authorizationService;

  public boolean allows(final RequestContext ctx, final CaptionSource source) {
    return authorizationService.decide(ctx, requirement(source), ResourceScope.global()).allowed();
  }

  public void require(final RequestContext ctx, final CaptionSource source) {
    authorizationService.require(ctx, requirement(source), ResourceScope.global());
  }

  private static PermissionRequirement requirement(final CaptionSource source) {
    return source.suppliesCaptions() ? CAPTIONS : AVAILABILITY;
  }
}
