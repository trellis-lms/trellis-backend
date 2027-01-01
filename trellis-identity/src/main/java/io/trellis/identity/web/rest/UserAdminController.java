package io.trellis.identity.web.rest;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.page.PageSize;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.useradmin.DeleteUserUseCase;
import io.trellis.identity.application.usecase.useradmin.GetUserUseCase;
import io.trellis.identity.application.usecase.useradmin.ListUserSessionsUseCase;
import io.trellis.identity.application.usecase.useradmin.ListUsersQuery;
import io.trellis.identity.application.usecase.useradmin.ListUsersUseCase;
import io.trellis.identity.application.usecase.useradmin.RestoreUserUseCase;
import io.trellis.identity.application.usecase.useradmin.RevokeUserSessionUseCase;
import io.trellis.identity.application.usecase.useradmin.RevokeUserSessionsUseCase;
import io.trellis.identity.application.usecase.useradmin.SetUserPasswordUseCase;
import io.trellis.identity.application.usecase.useradmin.SuspendUserUseCase;
import io.trellis.identity.application.usecase.useradmin.UpdateUserUseCase;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserDetailView;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserPage;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserSessionPage;
import io.trellis.identity.web.rest.dto.useradmin.DeletedUserView;
import io.trellis.identity.web.rest.dto.useradmin.RevokedSessionsView;
import io.trellis.identity.web.rest.dto.useradmin.SetUserPasswordRequest;
import io.trellis.identity.web.rest.dto.useradmin.UpdateUserRequest;
import io.trellis.identity.web.rest.dto.useradmin.UserAdminReasonRequest;
import io.trellis.identity.web.rest.mapper.UserAdminResponseMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administrator surface over the user directory and its sessions. */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
class UserAdminController {
  private final ListUsersUseCase listUsers;
  private final GetUserUseCase getUser;
  private final ListUserSessionsUseCase listUserSessions;
  private final SuspendUserUseCase suspendUser;
  private final RestoreUserUseCase restoreUser;
  private final RevokeUserSessionUseCase revokeUserSession;
  private final RevokeUserSessionsUseCase revokeUserSessions;
  private final SetUserPasswordUseCase setUserPassword;
  private final UpdateUserUseCase updateUser;
  private final DeleteUserUseCase deleteUser;

  @GetMapping
  AdminUserPage list(
      final RequestContext ctx,
      @RequestParam(defaultValue = PageSize.DEFAULT_TEXT) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final String q,
      @Parameter(schema = @Schema(implementation = UserStatus.class))
          @RequestParam(required = false)
          final String status,
      @Parameter(schema = @Schema(implementation = UserType.class)) @RequestParam(required = false)
          final String type,
      @RequestParam(required = false) final String role,
      @Parameter(schema = @Schema(type = "string", format = "date-time"))
          @RequestParam(required = false)
          final String createdFrom,
      @Parameter(schema = @Schema(type = "string", format = "date-time"))
          @RequestParam(required = false)
          final String createdTo,
      @Parameter(schema = @Schema(type = "string", format = "date-time"))
          @RequestParam(required = false)
          final String lastSignInFrom,
      @Parameter(schema = @Schema(type = "string", format = "date-time"))
          @RequestParam(required = false)
          final String lastSignInTo,
      @Parameter(schema = @Schema(type = "boolean")) @RequestParam(required = false)
          final String neverSignedIn) {
    final ListUsersQuery query =
        new ListUsersQuery(
            q,
            status,
            type,
            role,
            createdFrom,
            createdTo,
            lastSignInFrom,
            lastSignInTo,
            neverSignedIn);
    return UserAdminResponseMapper.toAdminUserPage(listUsers.execute(ctx, query, after, first));
  }

  @GetMapping("/{id}")
  AdminUserDetailView get(final RequestContext ctx, @PathVariable final long id) {
    return UserAdminResponseMapper.toAdminUserDetailView(getUser.execute(ctx, id));
  }

  @GetMapping("/{id}/sessions")
  AdminUserSessionPage sessions(
      final RequestContext ctx,
      @PathVariable final long id,
      @RequestParam(defaultValue = PageSize.DEFAULT_TEXT) final int first,
      @RequestParam(required = false) final String after) {
    return UserAdminResponseMapper.toAdminUserSessionPage(
        listUserSessions.execute(ctx, id, after, first));
  }

  @PatchMapping("/{id}")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public AdminUserDetailView update(
      final RequestContext ctx,
      @PathVariable final long id,
      @Valid @RequestBody final UpdateUserRequest request) {
    return UserAdminResponseMapper.toAdminUserDetailView(
        updateUser.execute(ctx, id, request.displayName(), request.email()));
  }

  @DeleteMapping("/{id}")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public DeletedUserView delete(final RequestContext ctx, @PathVariable final long id) {
    return UserAdminResponseMapper.toDeletedUserView(deleteUser.execute(ctx, id));
  }

  @PostMapping("/{id}/suspend")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public AdminUserDetailView suspend(
      final RequestContext ctx,
      @RequestHeader(HttpHeaderNames.IDEMPOTENCY_KEY) final String idempotencyKey,
      @PathVariable final long id,
      @Valid @RequestBody final UserAdminReasonRequest request) {
    return UserAdminResponseMapper.toAdminUserDetailView(
        suspendUser.execute(ctx, id, request.reason(), idempotencyKey));
  }

  @PostMapping("/{id}/password")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public AdminUserDetailView setPassword(
      final RequestContext ctx,
      @RequestHeader(HttpHeaderNames.IDEMPOTENCY_KEY) final String idempotencyKey,
      @PathVariable final long id,
      @Valid @RequestBody final SetUserPasswordRequest request) {
    return UserAdminResponseMapper.toAdminUserDetailView(
        setUserPassword.execute(ctx, id, request.newPassword(), request.reason(), idempotencyKey));
  }

  @PostMapping("/{id}/restore")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public AdminUserDetailView restore(
      final RequestContext ctx,
      @RequestHeader(HttpHeaderNames.IDEMPOTENCY_KEY) final String idempotencyKey,
      @PathVariable final long id,
      @Valid @RequestBody final UserAdminReasonRequest request) {
    return UserAdminResponseMapper.toAdminUserDetailView(
        restoreUser.execute(ctx, id, request.reason(), idempotencyKey));
  }

  @PostMapping("/{id}/sessions/{sessionId}/revoke")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public void revokeSession(
      final RequestContext ctx,
      @RequestHeader(HttpHeaderNames.IDEMPOTENCY_KEY) final String idempotencyKey,
      @PathVariable final long id,
      @PathVariable final long sessionId,
      @Valid @RequestBody final UserAdminReasonRequest request) {
    revokeUserSession.execute(ctx, id, sessionId, request.reason(), idempotencyKey);
  }

  @PostMapping("/{id}/sessions/revoke")
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public RevokedSessionsView revokeSessions(
      final RequestContext ctx,
      @RequestHeader(HttpHeaderNames.IDEMPOTENCY_KEY) final String idempotencyKey,
      @PathVariable final long id,
      @Valid @RequestBody final UserAdminReasonRequest request) {
    return UserAdminResponseMapper.toRevokedSessionsView(
        revokeUserSessions.execute(ctx, id, request.reason(), idempotencyKey));
  }
}
