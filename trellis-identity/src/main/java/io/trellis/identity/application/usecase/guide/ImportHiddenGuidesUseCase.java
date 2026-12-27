package io.trellis.identity.application.usecase.guide;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.dto.GuideLimits;
import io.trellis.identity.application.port.GuidePreferenceRepository;
import io.trellis.identity.application.port.TeachingAccess;
import io.trellis.identity.application.support.SelfCallers;
import io.trellis.identity.application.view.GuidePreferencesView;
import io.trellis.identity.domain.guide.GuideRole;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes over the guides a browser remembered as closed. A guide the user already has a choice for
 * is left alone, so a device that was offline for a while cannot close what was switched on since.
 * Teacher guides from someone who no longer teaches are skipped rather than refused, so one stale
 * entry cannot make a browser retry the whole import for ever.
 */
@Service
@RequiredArgsConstructor
public class ImportHiddenGuidesUseCase {
  private final GuidePreferenceRepository preferences;
  private final TeachingAccess teaching;

  /** One guide to record as closed; the key's shape is checked at the edge. */
  public record Guide(GuideRole role, String key) {}

  @Transactional
  public GuidePreferencesView execute(final RequestContext ctx, final List<Guide> guides) {
    final Long userId = SelfCallers.userIdOf(ctx);
    final boolean isTeacher = teaching.isTeacher(ctx);
    guides.stream()
        .filter(guide -> isTeacher || guide.role() != GuideRole.TEACHER)
        .forEach(
            guide ->
                preferences.saveIfAbsent(
                    userId,
                    guide.role(),
                    guide.key(),
                    false,
                    ctx.requestTime(),
                    GuideLimits.MAX_PER_USER));

    return new GuidePreferencesView(preferences.findByUser(userId));
  }
}
