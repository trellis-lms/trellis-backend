package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.platform.erasure.AccountDataEraser;
import io.trellis.platform.erasure.ErasureSubject;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Every way into the account, its sessions and what the person wrote as feedback. The {@code users}
 * row itself is the use case's to keep or remove.
 */
@Repository
@RequiredArgsConstructor
class IdentityAccountEraser implements AccountDataEraser {
  private final IdentityErasureRepository rows;

  /** Nothing here is work that others depend on. */
  @Override
  public boolean holdsData(final long userId) {
    return false;
  }

  @Override
  public void erase(final ErasureSubject subject) {
    final long userId = subject.userId();

    // Before the tokens: a queued mail is found through the token it carries.
    rows.deleteMailJobs(userId);
    rows.deleteActionTokens(userId);
    rows.deleteLinkRequests(userId);
    rows.deleteExternalIdentities(userId);
    rows.deleteCredential(userId);
    rows.clearSignInHistory(userId, subject.now(), SessionEndReason.ACCOUNT_DISABLED.name());
    rows.deletePreviews(userId);
    rows.deleteSessions(userId);
    rows.deleteRoleGrants(userId);
    rows.deleteRoleGrantRemovals(userId);
    rows.deleteGuidePreferences(userId);
    rows.deleteFeedback(userId);
    rows.eraseAdminReasons(userId, ErasureSubject.ERASED_TEXT);
  }
}
