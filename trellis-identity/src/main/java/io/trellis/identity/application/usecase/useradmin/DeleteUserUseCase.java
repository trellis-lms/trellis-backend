package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.AccountProtections;
import io.trellis.identity.application.view.AccountDeletion;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes an account in one transaction. An account that never proved its address, never signed in
 * and owns nothing is removed; any other is anonymised, as docs/guide/personal-data.md decides,
 * because scores, audit records and class history point at it. Not for the caller's own account,
 * the last administrator, a service account or a recovery account.
 */
@Service
@RequiredArgsConstructor
public class DeleteUserUseCase {

  private final UserRepository userRepository;
  private final ExternalIdentityRepository externalIdentities;
  private final PermissionHolders permissionHolders;
  private final AccountProtections protections;
  private final UserAdminQueries queries;
  private final List<AccountDataEraser> erasers;
  private final AccountAudit accountAudit;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_DELETE)
  @Transactional
  @Observed(name = "identity.user-admin.delete")
  public AccountDeletion execute(final RequestContext ctx, final long userId) {
    if (ActorIds.userIdOf(ctx.actor()).filter(caller -> caller == userId).isPresent()) {
      throw IdentityErrors.selfDelete();
    }
    final Instant now = ctx.requestTime();

    // Same lock order as suspension.
    permissionHolders.lockHolderChanges(IdentityPermissions.USER_MANAGE);
    final User user =
        userRepository
            .findAndLockUserById(userId)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
    protections.requireChangeable(user);
    if (permissionHolders.isOnlyActiveHolder(userId, IdentityPermissions.USER_MANAGE, now)) {
      throw IdentityErrors.lastAdminDelete();
    }

    final boolean unused = isUnused(user, now);
    final ErasureSubject subject = new ErasureSubject(userId, addresses(user), now);
    erasers.forEach(eraser -> eraser.erase(subject));
    if (unused) {
      userRepository.delete(userId);
    } else {
      userRepository.anonymise(userId, ErasureSubject.DELETED_NAME, now);
    }
    accountAudit.deleted(ctx, userId, !unused);

    return unused ? AccountDeletion.DELETED : AccountDeletion.ANONYMISED;
  }

  private boolean isUnused(final User user, final Instant now) {
    return user.status() == UserStatus.PENDING_VERIFICATION
        && queries.detail(user.id(), now).map(detail -> detail.lastSignInAt() == null).orElse(false)
        && erasers.stream().noneMatch(eraser -> eraser.holdsData(user.id()));
  }

  private List<String> addresses(final User user) {
    final List<String> addresses = new ArrayList<>(externalIdentities.emails(user.id()));
    if (user.email() != null) {
      addresses.add(user.email());
    }
    return addresses;
  }
}
