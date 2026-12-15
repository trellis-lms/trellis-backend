package io.trellis.identity.web.rest;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.usecase.authorization.GetMyCapabilitiesUseCase;
import io.trellis.identity.application.view.MyCapabilitiesView;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Self-service read of the permissions and relationship at one resource. */
@RestController
@RequestMapping("/api/me/capabilities")
@RequiredArgsConstructor
class MyCapabilitiesController {
  private final GetMyCapabilitiesUseCase getMyCapabilities;

  @GetMapping
  MyCapabilitiesView getMyCapabilities(final RequestContext ctx, @RequestParam final String scope) {
    return getMyCapabilities.execute(ctx, scope);
  }
}
