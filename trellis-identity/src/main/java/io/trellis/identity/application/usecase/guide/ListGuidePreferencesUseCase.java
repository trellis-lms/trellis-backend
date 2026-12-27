package io.trellis.identity.application.usecase.guide;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.port.GuidePreferenceRepository;
import io.trellis.identity.application.support.SelfCallers;
import io.trellis.identity.application.view.GuidePreferencesView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The caller's own guide choices. */
@Service
@RequiredArgsConstructor
public class ListGuidePreferencesUseCase {
  private final GuidePreferenceRepository preferences;

  @Transactional(readOnly = true)
  public GuidePreferencesView execute(final RequestContext ctx) {
    return new GuidePreferencesView(preferences.findByUser(SelfCallers.userIdOf(ctx)));
  }
}
