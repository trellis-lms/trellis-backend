package io.trellis.classroom.web.rest;

import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.classroom.application.teachingclass.usecase.reading.GetMyClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListMyClassesUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListMyClassmatesUseCase;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.classroom.application.teachingclass.view.MyClassView;
import io.trellis.classroom.web.rest.dto.MyClassmatePage;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The classes the signed-in student is in; any other class answers 404. */
@FeatureSwitched(ClassroomFeatureFlags.CLASSES)
@RestController
@RequestMapping("/api/me/classes")
@RequiredArgsConstructor
class MyClassController {
  private final ListMyClassesUseCase listMyClasses;
  private final GetMyClassUseCase getMyClass;
  private final ListMyClassmatesUseCase listMyClassmates;

  @GetMapping
  public List<MyClassListItemView> listMyClasses(final RequestContext ctx) {
    return listMyClasses.execute(ctx);
  }

  @GetMapping("/{id}")
  public MyClassView getMyClass(final RequestContext ctx, @PathVariable final String id) {
    return getMyClass.execute(ctx, id);
  }

  @GetMapping("/{id}/classmates")
  public MyClassmatePage listMyClassmates(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(required = false) final String q,
      @RequestParam(defaultValue = "" + ListMyClassmatesUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<String> page = listMyClassmates.execute(ctx, id, q, first, after);
    return new MyClassmatePage(page.items(), page.nextCursor(), page.hasNext());
  }
}
