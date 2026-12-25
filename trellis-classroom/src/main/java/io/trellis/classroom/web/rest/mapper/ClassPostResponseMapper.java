package io.trellis.classroom.web.rest.mapper;

import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.application.classpost.view.MyClassPostView;
import io.trellis.classroom.web.rest.dto.ClassPostPage;
import io.trellis.classroom.web.rest.dto.MyClassPostPage;
import io.trellis.common.page.CursorPage;

public final class ClassPostResponseMapper {
  private ClassPostResponseMapper() {}

  public static ClassPostPage toPostPage(final CursorPage<ClassPostView> page) {
    return new ClassPostPage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static MyClassPostPage toMyPostPage(final CursorPage<MyClassPostView> page) {
    return new MyClassPostPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
