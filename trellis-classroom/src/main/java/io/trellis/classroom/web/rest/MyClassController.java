package io.trellis.classroom.web.rest;

import io.trellis.classroom.application.teachingclass.usecase.reading.GetMyClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListMyClassesUseCase;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.classroom.application.teachingclass.view.MyClassView;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The classes the signed-in student is in; any other class answers 404. */
@RestController
@RequestMapping("/api/me/classes")
@RequiredArgsConstructor
class MyClassController {
  private final ListMyClassesUseCase listMyClasses;
  private final GetMyClassUseCase getMyClass;

  @GetMapping
  public List<MyClassListItemView> listMyClasses(final RequestContext ctx) {
    return listMyClasses.execute(ctx);
  }

  @GetMapping("/{id}")
  public MyClassView getMyClass(final RequestContext ctx, @PathVariable final String id) {
    return getMyClass.execute(ctx, id);
  }
}
