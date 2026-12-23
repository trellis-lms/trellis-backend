package io.trellis.classroom.application.teachingclass.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.teachingclass.mapper.RosterMapper;
import io.trellis.classroom.application.teachingclass.port.RosterQueries;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListInvitesUseCase {
  private final TeachingClasses classes;
  private final RosterQueries rosterQueries;
  private final UserDisplayNames displayNames;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_READ)
  @Transactional(readOnly = true)
  @Observed(name = "class-invite.list")
  public CursorPage<ClassInviteView> execute(
      final RequestContext ctx, final String classId, final ListInvitesQuery query) {
    final TeachingClass teachingClass = classes.requireOwned(ctx, classId);

    final Instant now = clock.instant();
    final CursorPage<ClassInvite> page =
        rosterQueries.pageInvites(teachingClass.id(), query.after(), query.first());
    final Map<Long, String> names =
        displayNames.namesOf(
            page.items().stream().map(ClassInvite::acceptedBy).filter(Objects::nonNull).toList());
    return page.map(
        invite ->
            RosterMapper.toInviteView(
                invite, now, invite.acceptedBy() == null ? null : names.get(invite.acceptedBy())));
  }
}
