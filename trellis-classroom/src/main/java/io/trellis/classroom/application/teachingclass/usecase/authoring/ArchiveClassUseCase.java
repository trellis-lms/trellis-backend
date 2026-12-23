package io.trellis.classroom.application.teachingclass.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.classroom.api.ClassArchiveBlockers;
import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.application.teachingclass.support.ClassViews;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Makes the class read-only and revokes its pending codes. The class row is locked first, so a code
 * being created at the same moment is either revoked here or refused, never left usable for a
 * restore to bring back. Open work another module gave the class (an exam round, a video
 * assignment) refuses the archive with the list of what blocks it, and the codes stay as they are.
 */
@Service
@RequiredArgsConstructor
public class ArchiveClassUseCase {
  static final String AUDIT_ACTION = "class.archived";

  private final TeachingClassRepository classRepository;
  private final ClassInviteRepository inviteRepository;
  private final TeachingClasses classes;
  private final ClassViews classViews;
  private final ObjectProvider<ClassArchiveBlockers> archiveBlockers;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = TeachingClass.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "class.archive")
  public ClassView execute(final RequestContext ctx, final String id, final long expectedVersion) {
    final TeachingClass teachingClass = classes.requireOwnedForUpdate(ctx, id);
    if (teachingClass.isArchived()) {
      throw ClassroomErrors.classArchived(id);
    }
    if (teachingClass.version() != expectedVersion) {
      throw ClassroomErrors.versionMismatch(id, teachingClass.version(), expectedVersion);
    }

    final List<ClassArchiveBlocker> blockers =
        archiveBlockers
            .orderedStream()
            .flatMap(source -> source.blockersOf(teachingClass.id()).stream())
            .toList();
    if (!blockers.isEmpty()) {
      throw ClassroomErrors.archiveBlocked(id, blockers);
    }

    final Instant now = clock.instant();
    final TeachingClass archived = teachingClass.archive(now);
    classRepository.update(archived);
    inviteRepository.revokePendingOf(archived.id(), now);
    return classViews.viewOf(archived);
  }
}
