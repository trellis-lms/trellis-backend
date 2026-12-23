package io.trellis.classroom.application.teachingclass.usecase.joining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.application.teachingclass.port.ClassMemberRepository;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.application.teachingclass.support.JoinNotices;
import io.trellis.classroom.application.teachingclass.support.MyClasses;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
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

/**
 * Joins a class with a code, in one transaction. Every code that cannot be used gives the same 404,
 * whatever the reason, so a code never reveals that a class exists.
 *
 * <p>Lock order is the class row ({@code FOR SHARE}) then the invite row ({@code FOR UPDATE}):
 * parallel accepts of one code queue on the invite and the later ones find it used; two different
 * codes of one class used at once by one student lock different invites, so the member insert
 * itself refuses the second active row and that join counts as "already a member".
 *
 * <p>Only a join that adds a member tells the teacher, so a repeated accept sends no second notice.
 */
@Service
@RequiredArgsConstructor
public class AcceptInviteUseCase {
  static final String AUDIT_ACTION = "class-invite.accepted";

  private final TeachingClassRepository classRepository;
  private final ClassInviteRepository inviteRepository;
  private final ClassMemberRepository memberRepository;
  private final MyClasses myClasses;
  private final JoinNotices joinNotices;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_JOIN)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = TeachingClass.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "class-invite.accept")
  public MyClassListItemView execute(final RequestContext ctx, final String typedCode) {
    final Long studentId = Caller.userId(ctx);
    final InviteCode code =
        InviteCode.parse(typedCode).orElseThrow(ClassroomErrors::inviteNotFound);

    final Long classId =
        inviteRepository.findClassIdOf(code).orElseThrow(ClassroomErrors::inviteNotFound);
    final TeachingClass teachingClass =
        classRepository.lockForShare(classId).orElseThrow(ClassroomErrors::inviteNotFound);
    final ClassInvite invite =
        inviteRepository
            .lockByCode(code)
            .filter(locked -> locked.classId().equals(classId))
            .orElseThrow(ClassroomErrors::inviteNotFound);
    if (teachingClass.isArchived() || teachingClass.isOwnedBy(studentId)) {
      throw ClassroomErrors.inviteNotFound();
    }

    if (invite.wasAcceptedBy(studentId) && memberRepository.isActiveMember(classId, studentId)) {
      return myClasses.listItemOf(classId, studentId);
    }

    final Instant now = clock.instant();
    if (!invite.isUsableAt(now)) {
      throw ClassroomErrors.inviteNotFound();
    }

    inviteRepository.markAccepted(invite.id(), studentId, now);
    if (memberRepository.join(classId, studentId, invite.id(), now)) {
      joinNotices.studentJoined(ctx, teachingClass, invite, studentId, now);
    }
    return myClasses.listItemOf(classId, studentId);
  }
}
