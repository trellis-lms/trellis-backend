package io.trellis.classroom.application.teachingclass.usecase.roster;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.ClassMemberRepository;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ends a student's membership. The row stays as a former member and nothing the student did is
 * deleted; coming back needs a new code and makes a new row.
 */
@Service
@RequiredArgsConstructor
public class RemoveMemberUseCase {
  static final String AUDIT_ACTION = "class-member.removed";

  private final ClassMemberRepository memberRepository;
  private final TeachingClasses classes;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = TeachingClass.AGGREGATE_TYPE,
      aggregateId = "#classId")
  @Observed(name = "class-member.remove")
  public void execute(final RequestContext ctx, final String classId, final String studentId) {
    final TeachingClass teachingClass = classes.requireActiveForShare(ctx, classId);

    final boolean removed =
        Caller.parseId(studentId)
            .map(id -> memberRepository.remove(teachingClass.id(), id, clock.instant()))
            .orElse(false);
    if (!removed) {
      throw ClassroomErrors.memberNotFound(classId, studentId);
    }
  }
}
