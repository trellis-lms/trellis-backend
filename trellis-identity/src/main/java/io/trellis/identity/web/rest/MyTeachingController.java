package io.trellis.identity.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.teaching.GetMyTeachingUseCase;
import io.trellis.identity.application.usecase.teaching.StartTeachingUseCase;
import io.trellis.identity.application.view.MyTeachingView;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own teaching role; neither call takes a user or a role. */
@RestController
@RequestMapping("/api/me/teaching")
@RequiredArgsConstructor
class MyTeachingController {
  private final GetMyTeachingUseCase getMyTeaching;
  private final StartTeachingUseCase startTeaching;

  @GetMapping
  public MyTeachingView getMyTeaching(final RequestContext ctx) {
    return getMyTeaching.execute(ctx);
  }

  @PostMapping
  @RateLimited(policy = IdentityRateLimitPolicies.TEACHING_START)
  public MyTeachingView startTeaching(final RequestContext ctx) {
    return startTeaching.execute(ctx);
  }
}
