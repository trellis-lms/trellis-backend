package io.trellis.classroom.web.rest.mapper;

import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import io.trellis.classroom.application.teachingclass.view.ClassListView;
import io.trellis.classroom.application.teachingclass.view.ClassMemberView;
import io.trellis.classroom.web.rest.dto.ClassInvitePage;
import io.trellis.classroom.web.rest.dto.ClassMemberPage;
import io.trellis.classroom.web.rest.dto.ClassPage;
import io.trellis.common.page.CursorPage;

public final class ClassResponseMapper {
  private ClassResponseMapper() {}

  public static ClassPage toClassPage(final ClassListView list) {
    return new ClassPage(
        list.page().items(), list.page().nextCursor(), list.page().hasNext(), list.totals());
  }

  public static ClassMemberPage toMemberPage(final CursorPage<ClassMemberView> page) {
    return new ClassMemberPage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static ClassInvitePage toInvitePage(final CursorPage<ClassInviteView> page) {
    return new ClassInvitePage(page.items(), page.nextCursor(), page.hasNext());
  }
}
