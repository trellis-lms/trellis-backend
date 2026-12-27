package io.trellis.identity.application.usecase.guide;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;
import io.trellis.identity.api.dto.GuideLimits;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.GuidePreferenceRepository;
import io.trellis.identity.application.port.TeachingAccess;
import io.trellis.identity.application.support.SelfCallers;
import io.trellis.identity.application.view.GuidePreferenceView;
import io.trellis.identity.domain.guide.GuideRole;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Switches one of the caller's guides on or off; the last write wins. Only a teacher has teacher
 * guides.
 */
@Service
@RequiredArgsConstructor
public class SetGuidePreferenceUseCase {
  private static final Pattern KEY = Pattern.compile(GuideLimits.KEY_PATTERN);

  private final GuidePreferenceRepository preferences;
  private final TeachingAccess teaching;

  @Transactional
  public GuidePreferenceView execute(
      final RequestContext ctx, final GuideRole role, final String key, final boolean enabled) {
    final Long userId = SelfCallers.userIdOf(ctx);
    if (!KEY.matcher(key).matches()) {
      throw IdentityErrors.guideKeyInvalid();
    }
    if (role == GuideRole.TEACHER && !teaching.isTeacher(ctx)) {
      throw new ForbiddenException();
    }

    final boolean stored =
        preferences.save(userId, role, key, enabled, ctx.requestTime(), GuideLimits.MAX_PER_USER);
    if (!stored) {
      throw IdentityErrors.guideLimitReached();
    }

    return new GuidePreferenceView(role, key, enabled);
  }
}
