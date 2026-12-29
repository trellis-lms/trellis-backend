package io.trellis.identity.application.usecase.provisioning;

import io.trellis.common.context.RequestContext;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.FirstAccountProvisioning;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** See {@link FirstAccountProvisioning}. */
@Service
@RequiredArgsConstructor
public class CreateFirstAccountUseCase implements FirstAccountProvisioning {
  private static final int PASSWORD_MIN_LENGTH = 8;
  private static final int PASSWORD_MAX_LENGTH = 128;

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final RoleGrantStore roleGrantStore;
  private final AccountAudit accountAudit;

  @Override
  @Transactional
  public Outcome create(
      final RequestContext ctx,
      final String address,
      final String temporaryPassword,
      final List<String> roles) {
    final EmailAddress email = EmailAddress.of(address);
    if (userRepository.userByEmail(email).isPresent()) {
      return Outcome.ALREADY_EXISTS;
    }
    if (temporaryPassword == null
        || temporaryPassword.isBlank()
        || temporaryPassword.length() < PASSWORD_MIN_LENGTH
        || temporaryPassword.length() > PASSWORD_MAX_LENGTH) {
      return Outcome.PASSWORD_REFUSED;
    }
    final Instant now = ctx.requestTime();
    final String passwordHash = passwordHasher.hash(temporaryPassword);
    final User user =
        userRepository.createUser(
            new NewUser(
                UserType.USER, email.value(), email.localPart(), UserStatus.ACTIVE, now, now, now),
            passwordHash);
    userRepository.setTemporaryPassword(user.id(), passwordHash, now);
    roles.forEach(
        role ->
            roleGrantStore.grant(
                user.id(),
                GrantSubjectType.USER,
                role,
                ResourceScope.global(),
                now,
                ctx.actor().id(),
                null));
    accountAudit.firstAccountCreated(ctx, user);
    return Outcome.CREATED;
  }
}
