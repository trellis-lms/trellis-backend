package io.trellis.classroom.application.teachingclass.usecase.invites;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.mapper.RosterMapper;
import io.trellis.classroom.application.teachingclass.support.InviteCodes;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Makes one single-use code. The class row is held {@code FOR SHARE}, so an archive running at the
 * same time either sees this code and revokes it, or this command sees the archive and is refused.
 */
@Service
@RequiredArgsConstructor
public class CreateInviteUseCase {
  static final String AUDIT_ACTION = "class-invite.created";

  private final TeachingClasses classes;
  private final InviteCodes inviteCodes;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ClassInvite.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "class-invite.create")
  public ClassInviteView execute(
      final RequestContext ctx, final String classId, final String idempotencyKey) {
    final TeachingClass teachingClass = classes.requireActiveForShare(ctx, classId);

    final Instant now = clock.instant();
    final ClassInvite invite = inviteCodes.issue(teachingClass.id(), Caller.userId(ctx), now);
    return RosterMapper.toInviteView(invite, now, null);
  }
}
