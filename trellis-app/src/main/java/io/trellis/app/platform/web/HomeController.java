package io.trellis.app.platform.web;

import io.trellis.app.platform.application.usecase.home.GetLearnerHomeUseCase;
import io.trellis.app.platform.application.usecase.home.GetTeacherHomeUseCase;
import io.trellis.app.platform.dto.home.LearnerHomeView;
import io.trellis.app.platform.dto.home.TeacherHomeView;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST for the two home pages, each about the signed-in user. */
@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
class HomeController {
  private final GetLearnerHomeUseCase learnerHome;
  private final GetTeacherHomeUseCase teacherHome;

  @GetMapping("/learner")
  public LearnerHomeView getLearnerHome(final RequestContext ctx) {
    return learnerHome.execute(ctx);
  }

  @GetMapping("/teacher")
  public TeacherHomeView getTeacherHome(final RequestContext ctx) {
    return teacherHome.execute(ctx);
  }
}
