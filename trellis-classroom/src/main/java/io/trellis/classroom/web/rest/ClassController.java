package io.trellis.classroom.web.rest;

import io.trellis.classroom.api.security.ClassroomFeatureFlags;
import io.trellis.classroom.api.security.ClassroomRateLimitPolicies;
import io.trellis.classroom.application.teachingclass.usecase.authoring.ArchiveClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.authoring.CreateClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.authoring.EditClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.authoring.RestoreClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.invites.CreateInviteUseCase;
import io.trellis.classroom.application.teachingclass.usecase.invites.RevokeInviteUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.GetClassUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListClassesQuery;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListClassesUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListInvitesQuery;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListInvitesUseCase;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListMembersQuery;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListMembersUseCase;
import io.trellis.classroom.application.teachingclass.usecase.roster.RemoveMemberUseCase;
import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.web.rest.dto.ClassInvitePage;
import io.trellis.classroom.web.rest.dto.ClassMemberPage;
import io.trellis.classroom.web.rest.dto.ClassPage;
import io.trellis.classroom.web.rest.dto.ClassRequest;
import io.trellis.classroom.web.rest.mapper.ClassResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST for the classes of their teacher. Edit, archive and restore require the ETag in If-Match.
 */
@FeatureSwitched(ClassroomFeatureFlags.CLASSES)
@RestController
@RequestMapping("/api/classes")
@RequiredArgsConstructor
class ClassController {
  private final ListClassesUseCase listClasses;
  private final GetClassUseCase getClass;
  private final CreateClassUseCase createClass;
  private final EditClassUseCase editClass;
  private final ArchiveClassUseCase archiveClass;
  private final RestoreClassUseCase restoreClass;
  private final ListMembersUseCase listMembers;
  private final RemoveMemberUseCase removeMember;
  private final ListInvitesUseCase listInvites;
  private final CreateInviteUseCase createInvite;
  private final RevokeInviteUseCase revokeInvite;

  @GetMapping
  public ClassPage listClasses(
      final RequestContext ctx,
      @RequestParam(defaultValue = "false") final boolean archived,
      @RequestParam(required = false) final String q,
      @RequestParam(defaultValue = "" + ListClassesQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return ClassResponseMapper.toClassPage(
        listClasses.execute(ctx, new ListClassesQuery(archived, q, first, after)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ClassView> getTeachingClass(
      final RequestContext ctx, @PathVariable final String id) {
    return withETag(getClass.execute(ctx, id));
  }

  @PostMapping
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassView> createClass(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final ClassRequest request) {
    final ClassView created = createClass.execute(ctx, request.toDetails(), idempotencyKey);
    return ResponseEntity.created(URI.create("/api/classes/" + created.id()))
        .eTag(VersionETags.of(created.version()))
        .body(created);
  }

  @PutMapping("/{id}")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassView> editClass(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final ClassRequest request) {
    return withETag(
        editClass.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch), request.toDetails()));
  }

  @PostMapping("/{id}/archive")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassView> archiveClass(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(archiveClass.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch)));
  }

  @PostMapping("/{id}/restore")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassView> restoreClass(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    return withETag(restoreClass.execute(ctx, id, ClassroomETags.expectedVersion(ifMatch)));
  }

  @GetMapping("/{id}/members")
  public ClassMemberPage listMembers(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(defaultValue = "false") final boolean includeRemoved,
      @RequestParam(defaultValue = "" + ListMembersQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return ClassResponseMapper.toMemberPage(
        listMembers.execute(ctx, id, new ListMembersQuery(includeRemoved, first, after)));
  }

  @DeleteMapping("/{id}/members/{studentId}")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<Void> removeMember(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String studentId) {
    removeMember.execute(ctx, id, studentId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/invites")
  public ClassInvitePage listInvites(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(defaultValue = "" + ListInvitesQuery.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return ClassResponseMapper.toInvitePage(
        listInvites.execute(ctx, id, new ListInvitesQuery(first, after)));
  }

  @PostMapping("/{id}/invites")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ResponseEntity<ClassInviteView> createInvite(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey) {
    final ClassInviteView created = createInvite.execute(ctx, id, idempotencyKey);
    return ResponseEntity.created(URI.create("/api/classes/" + id + "/invites/" + created.id()))
        .body(created);
  }

  @DeleteMapping("/{id}/invites/{inviteId}")
  @RateLimited(policy = ClassroomRateLimitPolicies.WRITE)
  public ClassInviteView revokeInvite(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String inviteId) {
    return revokeInvite.execute(ctx, id, inviteId);
  }

  private static ResponseEntity<ClassView> withETag(final ClassView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
