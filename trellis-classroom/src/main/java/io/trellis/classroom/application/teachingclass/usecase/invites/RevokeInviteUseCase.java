package io.trellis.classroom.application.teachingclass.usecase.invites;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.mapper.RosterMapper;
import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Only a pending code can be revoked: one a student just used stays used. */
@Service
@RequiredArgsConstructor
public class RevokeInviteUseCase {
  static final String AUDIT_ACTION = "class-invite.revoked";

  private final ClassInviteRepository inviteRepository;
  private final TeachingClasses classes;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ClassInvite.AGGREGATE_TYPE,
      aggregateId = "#inviteId")
  @Observed(name = "class-invite.revoke")
  public ClassInviteView execute(
      final RequestContext ctx, final String classId, final String inviteId) {
    final TeachingClass teachingClass = classes.requireActiveForShare(ctx, classId);
    final ClassInvite invite =
        Caller.parseId(inviteId)
            .flatMap(inviteRepository::lockById)
            .filter(found -> found.classId().equals(teachingClass.id()))
            .orElseThrow(ClassroomErrors::inviteNotFound);

    final Instant now = clock.instant();
    if (!invite.isUsableAt(now)) {
      throw ClassroomErrors.inviteNotPending(classId, inviteId);
    }

    inviteRepository.revoke(invite.id(), now);
    return RosterMapper.toInviteView(
        inviteRepository.lockById(invite.id()).orElseThrow(), now, null);
  }
}
