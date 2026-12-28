package io.trellis.classroom.web.rest;

import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.classroom.api.security.ClassroomRateLimitPolicies;
import io.trellis.classroom.application.classpost.usecase.authoring.CreateClassPostsUseCase;
import io.trellis.classroom.application.classpost.usecase.authoring.DeleteClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.authoring.EditClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.authoring.PinClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.authoring.PublishClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.authoring.UnpinClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.reading.ClassPostsQuery;
import io.trellis.classroom.application.classpost.usecase.reading.GetClassPostUseCase;
import io.trellis.classroom.application.classpost.usecase.reading.ListClassPostsUseCase;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.web.rest.dto.ClassPostPage;
import io.trellis.classroom.web.rest.dto.ClassPostRequest;
import io.trellis.classroom.web.rest.dto.ClassPostsRequest;
import io.trellis.classroom.web.rest.mapper.ClassPostResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST for the posts of a teacher's classes. Every change to a post requires its ETag. */
@FeatureSwitched(ClassroomFeatureFlags.CLASSES)
@RestController
@RequiredArgsConstructor
class ClassPostController {
  private final CreateClassPostsUseCase createPosts;
  private final ListClassPostsUseCase listPosts;
  private final GetClassPostUseCase getPost;
  private final EditClassPostUseCase editPost;
  private final PublishClassPostUseCase publishPost;
  private final PinClassPostUseCase pinPost;
  private final UnpinClassPostUseCase unpinPost;
  private final DeleteClassPostUseCase deletePost;

  @PostMapping("/api/class-posts")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<List<ClassPostView>> createClassPosts(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final ClassPostsRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(createPosts.execute(ctx, request.toNewPosts(), idempotencyKey));
  }

  @GetMapping("/api/classes/{id}/posts")
  public ClassPostPage listClassPosts(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(required = false) final ClassPostState state,
      @RequestParam(defaultValue = "" + ClassPostsQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return ClassPostResponseMapper.toPostPage(
        listPosts.execute(ctx, id, new ClassPostsQuery(state, first, after)));
  }

  @GetMapping("/api/class-posts/{id}")
  public ResponseEntity<ClassPostView> getClassPost(
      final RequestContext ctx, @PathVariable final String id) {
    return withETag(getPost.execute(ctx, id));
  }

  @PutMapping("/api/class-posts/{id}")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassPostView> editClassPost(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final ClassPostRequest request) {
    return withETag(
        editPost.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch), request.toDetails()));
  }

  @PostMapping("/api/class-posts/{id}/publication")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassPostView> publishClassPost(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(publishPost.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch)));
  }

  @PutMapping("/api/class-posts/{id}/pin")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassPostView> pinClassPost(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(pinPost.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch)));
  }

  @DeleteMapping("/api/class-posts/{id}/pin")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassPostView> unpinClassPost(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(unpinPost.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch)));
  }

  @DeleteMapping("/api/class-posts/{id}")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<Void> deleteClassPost(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    deletePost.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch));
    return ResponseEntity.noContent().build();
  }

  private static ResponseEntity<ClassPostView> withETag(final ClassPostView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
