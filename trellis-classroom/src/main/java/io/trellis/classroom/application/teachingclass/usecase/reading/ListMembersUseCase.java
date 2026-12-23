package io.trellis.classroom.application.teachingclass.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.classroom.application.teachingclass.mapper.RosterMapper;
import io.trellis.classroom.application.teachingclass.port.RosterQueries;
import io.trellis.classroom.application.teachingclass.support.ClassViews;
import io.trellis.classroom.application.teachingclass.support.TeachingClasses;
import io.trellis.classroom.application.teachingclass.view.ClassMemberView;
import io.trellis.classroom.application.teachingclass.view.MemberRecord;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListMembersUseCase {
  private final TeachingClasses classes;
  private final RosterQueries rosterQueries;
  private final UserDisplayNames displayNames;

  @SecurityAudited(value = SecurityAction.CLASS_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ClassroomPermissions.CLASS_READ)
  @Transactional(readOnly = true)
  @Observed(name = "class-member.list")
  public CursorPage<ClassMemberView> execute(
      final RequestContext ctx, final String classId, final ListMembersQuery query) {
    final TeachingClass teachingClass = classes.requireOwned(ctx, classId);

    final CursorPage<MemberRecord> page =
        rosterQueries.pageMembers(
            teachingClass.id(), query.includeRemoved(), query.after(), query.first());
    final Map<Long, String> names =
        displayNames.namesOf(page.items().stream().map(MemberRecord::studentId).toList());
    return page.map(
        member ->
            RosterMapper.toMemberView(
                member, names.getOrDefault(member.studentId(), ClassViews.UNKNOWN_NAME)));
  }
}
