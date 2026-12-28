package io.trellis.classroom.web.rest;

import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.classroom.api.security.ClassroomRateLimitPolicies;
import io.trellis.classroom.application.teachingclass.usecase.joining.AcceptInviteUseCase;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.classroom.web.rest.dto.InviteAcceptRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** A student joins a class with an invite code. Every unusable code answers the same 404. */
@FeatureSwitched(ClassroomFeatureFlags.CLASSES)
@RestController
@RequestMapping("/api/class-invites")
@RequiredArgsConstructor
class ClassInviteController {
  private final AcceptInviteUseCase acceptInvite;

  @PostMapping("/accept")
  @RateLimited(policy = ClassroomRateLimitPolicies.INVITE_ACCEPT)
  public MyClassListItemView acceptInvite(
      final RequestContext ctx, @Valid @RequestBody final InviteAcceptRequest request) {
    return acceptInvite.execute(ctx, request.code());
  }
}
