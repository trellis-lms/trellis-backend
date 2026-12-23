package io.trellis.classroom.web.rest.mapper;

import io.trellis.classroom.application.teachingclass.view.ClassListView;
import io.trellis.classroom.web.rest.dto.ClassPage;

public final class ClassResponseMapper {
  private ClassResponseMapper() {}

  public static ClassPage toClassPage(final ClassListView list) {
    return new ClassPage(
        list.page().items(), list.page().nextCursor(), list.page().hasNext(), list.totals());
  }
}
