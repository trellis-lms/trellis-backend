package io.trellis.classroom.web.rest;

import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.classroom.application.classpost.usecase.reading.ClassPostsQuery;
import io.trellis.classroom.application.classpost.usecase.reading.GetMyClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.reading.ListMyClassPostsUseCase;
import io.trellis.classroom.application.classpost.view.MyClassPostView;
import io.trellis.classroom.web.rest.dto.MyClassPostPage;
import io.trellis.classroom.web.rest.mapper.ClassPostResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The published posts of the signed-in student's classes; anything else answers 404. */
@FeatureSwitched(ClassroomFeatureFlags.CLASSES)
@RestController
@RequiredArgsConstructor
class MyClassPostController {
  private final ListMyClassPostsUseCase listMyPosts;
  private final GetMyClassPostUseCase getMyPost;

  @GetMapping("/api/me/classes/{id}/posts")
  public MyClassPostPage listMyClassPosts(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(defaultValue = "" + ClassPostsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return ClassPostResponseMapper.toMyPostPage(
        listMyPosts.execute(ctx, id, new ClassPostsQuery(null, first, after)));
  }

  @GetMapping("/api/me/class-posts/{id}")
  public MyClassPostView getMyClassPost(final RequestContext ctx, @PathVariable final String id) {
    return getMyPost.execute(ctx, id);
  }
}
