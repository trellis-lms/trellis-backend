package io.trellis.identity.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.guide.ImportHiddenGuidesUseCase;
import io.trellis.identity.application.usecase.guide.ListGuidePreferencesUseCase;
import io.trellis.identity.application.usecase.guide.SetGuidePreferenceUseCase;
import io.trellis.identity.application.view.GuidePreferenceView;
import io.trellis.identity.application.view.GuidePreferencesView;
import io.trellis.identity.domain.guide.GuideRole;
import io.trellis.identity.web.rest.dto.guide.ImportHiddenGuidesRequest;
import io.trellis.identity.web.rest.dto.guide.SetGuidePreferenceRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own guide switches. */
@RestController
@RequestMapping("/api/me/guides")
@RequiredArgsConstructor
class MyGuideController {
  private final ListGuidePreferencesUseCase listGuidePreferences;
  private final SetGuidePreferenceUseCase setGuidePreference;
  private final ImportHiddenGuidesUseCase importHiddenGuides;

  @GetMapping
  public GuidePreferencesView listMyGuides(final RequestContext ctx) {
    return listGuidePreferences.execute(ctx);
  }

  @PutMapping("/{role}/{key}")
  @RateLimited(policy = IdentityRateLimitPolicies.GUIDE_WRITE)
  public GuidePreferenceView setMyGuide(
      final RequestContext ctx,
      @PathVariable final GuideRole role,
      @PathVariable final String key,
      @Valid @RequestBody final SetGuidePreferenceRequest request) {
    return setGuidePreference.execute(ctx, role, key, request.enabled());
  }

  @PostMapping("/import")
  @RateLimited(policy = IdentityRateLimitPolicies.GUIDE_WRITE)
  public GuidePreferencesView importMyHiddenGuides(
      final RequestContext ctx, @Valid @RequestBody final ImportHiddenGuidesRequest request) {
    final List<ImportHiddenGuidesUseCase.Guide> guides =
        request.items().stream()
            .map(item -> new ImportHiddenGuidesUseCase.Guide(item.role(), item.key()))
            .toList();
    return importHiddenGuides.execute(ctx, guides);
  }
}
