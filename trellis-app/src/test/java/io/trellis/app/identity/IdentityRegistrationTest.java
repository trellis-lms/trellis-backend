package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.atMost;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.IdentityRegistrationFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.error.TrellisException;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.usecase.password.ResetPasswordUseCase;
import io.trellis.identity.application.usecase.registration.ContestPendingRegistrationUseCase;
import io.trellis.identity.application.usecase.registration.RegisterUseCase;
import io.trellis.identity.application.usecase.registration.ResendVerificationUseCase;
import io.trellis.identity.application.usecase.registration.VerifyEmailUseCase;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobEntity;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobRepository;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventRecord;
import io.trellis.platform.audit.AuditEventStore;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

@SecurityTestContext
@RequiredArgsConstructor
class IdentityRegistrationTest {
  private static final String OTHER_PASSWORD = "Another-password-43!";

  @LocalServerPort private int port;

  private final IdentityRegistrationFixtures fixtures;
  private final IdentityFixtures transactions;
  private final IdentityApi api;
  private final RegisterUseCase register;
  private final ContestPendingRegistrationUseCase contest;
  private final VerifyEmailUseCase verifyEmail;
  private final ResendVerificationUseCase resend;
  private final ResetPasswordUseCase resetPassword;
  private final UserRepository users;
  private final IdentityMailJobRepository mailJobs;
  private final IdentityMailDelivery delivery;
  private final MailWorkerFixture workers;
  private final AuditEventStore auditEvents;
  private final TestApiClient http;
  private final Set<Long> ownedJobs = new HashSet<>();

  @AfterEach
  void removeOwnedMailJobs() {
    mailJobs.deleteAllById(ownedJobs);
  }

  @Test
  void registrationQueuesEncryptedMail() throws Exception {
    // Given
    val account = fixtures.registration();
    val existingJobs = jobIds();

    // When
    val response = api.register(port, account);

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    val added = jobIds();
    added.removeAll(existingJobs);
    ownedJobs.addAll(added);
    assertEquals(1, added.size());
    val encrypted = mailJobs.findById(added.iterator().next()).orElseThrow().getPayload();
    assertFalse(encrypted.contains(account.email()));
    assertFalse(encrypted.contains("tr_ac_"));
    verifyNoInteractions(delivery);
  }

  @Test
  void aKnownAddressIsAnsweredExactlyLikeANewOne() throws Exception {
    // Given
    val active = users.userById(transactions.nativeUser(UserStatus.ACTIVE)).orElseThrow();
    val suspended = users.userById(transactions.nativeUser(UserStatus.DISABLED)).orElseThrow();
    val existingJobs = jobIds();

    // When
    val fresh = api.register(port, fixtures.registration());
    val known = api.register(port, attempt(active.email()));
    val disabled = api.register(port, attempt(suspended.email()));
    own(existingJobs);

    // Then
    for (val response : List.of(fresh, known, disabled)) {
      assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
      assertEquals("", response.body());
      assertEquals(comparable(fresh), comparable(response));
    }
    // The new account's link and the active account's notice; a suspended one gets nothing.
    assertEquals(2, ownedJobs.size());
  }

  @Test
  void anActiveAccountIsToldInTheRequestersLanguageAndKeptAsItWas() throws Exception {
    // Given
    val userId = transactions.nativeUser(UserStatus.ACTIVE);
    val account = users.userById(userId).orElseThrow();
    val existingJobs = jobIds();

    // When
    val response =
        http.request(
            port,
            "POST",
            "/api/auth/register",
            null,
            attempt(account.email()),
            Map.of("Accept-Language", "vi"));
    own(existingJobs);
    workers.worker().tick();

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    val locale = ArgumentCaptor.forClass(Locale.class);
    verify(delivery)
        .sendAccountExistsNotice(
            eq(account.email()),
            eq(account.displayName()),
            eq(false),
            anyString(),
            locale.capture());
    assertEquals("vi", locale.getValue().getLanguage());
    assertEquals(account, users.userById(userId).orElseThrow());
    assertEquals(
        HttpStatus.OK.value(),
        api.login(port, account.email(), IdentityFixtures.PASSWORD).statusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        api.login(port, account.email(), OTHER_PASSWORD).statusCode());
    assertEquals(
        List.of("identity.register-existing"),
        auditRecords(new AuditEventFilter("Identity", userId.toString(), null, null, null)).stream()
            .map(AuditEventRecord::action)
            .filter(action -> action.startsWith("identity.register"))
            .toList());
  }

  @Test
  void theOwnerOfAnAddressAStrangerRegisteredFirstDecidesThePassword() throws Exception {
    // Given: the stranger registers, and the link is mailed to the owner
    val email = fixtures.registration().email();
    val existingJobs = jobIds();
    api.register(port, new IdentityApi.Registration(email, OTHER_PASSWORD, "Stranger"));
    own(existingJobs);
    workers.worker().tick();
    val link = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendEmailVerification(eq(email), link.capture(), any());

    // When: the owner registers the same address
    val beforeOwner = jobIds();
    val response =
        api.register(port, new IdentityApi.Registration(email, IdentityFixtures.PASSWORD, "Owner"));
    own(beforeOwner);
    workers.worker().tick();

    // Then: a code instead of a link, and the stranger's link is dead
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendFinishSignUpCode(eq(email), code.capture(), any());
    verify(delivery).sendEmailVerification(eq(email), anyString(), any());
    assertEquals(
        HttpStatus.BAD_REQUEST.value(), api.verifyEmail(port, link.getValue()).statusCode());

    // And: the password the owner sets is the only one that ever works
    assertEquals(
        HttpStatus.NO_CONTENT.value(),
        api.resetPassword(port, email, code.getValue(), IdentityFixtures.PASSWORD).statusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(), api.login(port, email, OTHER_PASSWORD).statusCode());
    assertEquals(
        HttpStatus.OK.value(), api.login(port, email, IdentityFixtures.PASSWORD).statusCode());
    assertEquals(
        HttpStatus.BAD_REQUEST.value(), api.verifyEmail(port, link.getValue()).statusCode());
  }

  @Test
  void aSecondRegistrationTakesThePasswordEvenWithTheMailBudgetSpent() throws Exception {
    // Given: a pending account whose mail budget is already used up. The later steps call the use
    // cases, so this file stays inside the one-address recovery quota it shares.
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    workers.worker().tick();
    val link = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendEmailVerification(eq(email), link.capture(), any());
    val existingCodeJobs = jobIds();
    // Over HTTP: that is where the mail budget is drawn on.
    api.forgotPassword(port, email);
    own(existingCodeJobs);
    workers.worker().tick();
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendPasswordResetCode(eq(email), any(), code.capture(), any());
    val existingJobs = jobIds();

    // When
    val response = api.register(port, attempt(email));

    // Then: nothing mailed, yet neither password nor the link works any more
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    assertEquals(existingJobs, jobIds());
    assertThrows(
        TrellisException.class, () -> verifyEmail.execute(fixtures.context(), link.getValue()));
    assertTrue(users.credentialsByEmail(EmailAddress.of(email)).isEmpty());
    for (val password : List.of(pending.registration().password(), OTHER_PASSWORD)) {
      assertEquals(HttpStatus.UNAUTHORIZED.value(), api.login(port, email, password).statusCode());
    }
    val user = users.userById(pending.userId()).orElseThrow();
    assertEquals(EmailAddress.of(email).localPart(), user.displayName());
    assertEquals(UserStatus.PENDING_VERIFICATION, user.status());
    assertEquals(
        1,
        auditRecords(
                new AuditEventFilter("Identity", pending.userId().toString(), null, null, null))
            .stream()
            .filter(record -> record.action().equals("identity.registration-contested"))
            .count());

    // And: the code mailed before still lets the owner in
    resetPassword.execute(fixtures.context(), email, code.getValue(), IdentityFixtures.PASSWORD);
    assertEquals(
        HttpStatus.OK.value(), api.login(port, email, IdentityFixtures.PASSWORD).statusCode());
  }

  @Test
  void resendForAContestedAddressMailsACodeAndNoLink() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    contest.execute(fixtures.context(), EmailAddress.of(email));
    workers.worker().tick();
    val existingJobs = jobIds();

    // When
    resend.execute(fixtures.context(), email);
    own(existingJobs);
    workers.worker().tick();

    // Then
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendPasswordResetCode(eq(email), isNull(), code.capture(), any());
    // Only the link of the first registration, queued before the second one.
    verify(delivery, atMost(1)).sendEmailVerification(eq(email), anyString(), any());
    resetPassword.execute(fixtures.context(), email, code.getValue(), IdentityFixtures.PASSWORD);
    assertEquals(
        HttpStatus.OK.value(), api.login(port, email, IdentityFixtures.PASSWORD).statusCode());
  }

  @RepeatedTest(8)
  void verificationRacingASecondRegistrationLeavesOneCleanOutcome() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    workers.worker().tick();
    val link = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendEmailVerification(eq(email), link.capture(), any());
    val start = new CountDownLatch(1);

    // When: the use cases directly, so repeating this spends no request quota
    final boolean verified;
    try (val executor = Executors.newFixedThreadPool(2)) {
      final Future<Boolean> verifying =
          executor.submit(
              () -> {
                start.await();
                try {
                  verifyEmail.execute(fixtures.context(), link.getValue());
                  return true;
                } catch (final TrellisException deadLink) {
                  assertEquals(IdentityErrorCode.ACTION_TOKEN_INVALID, deadLink.errorCode());
                  return false;
                }
              });
      final Future<?> contesting =
          executor.submit(
              () -> {
                start.await();
                contest.execute(fixtures.context(), EmailAddress.of(email));
                return null;
              });
      start.countDown();
      verified = verifying.get(30, TimeUnit.SECONDS);
      contesting.get(30, TimeUnit.SECONDS);
    }

    // Then: active with its password, or pending without one and the link dead
    val user = users.userById(pending.userId()).orElseThrow();
    val hasPassword = users.credentialsByEmail(EmailAddress.of(email)).isPresent();
    if (verified) {
      assertEquals(UserStatus.ACTIVE, user.status());
      assertTrue(hasPassword);
    } else {
      assertEquals(UserStatus.PENDING_VERIFICATION, user.status());
      assertFalse(hasPassword);
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"register", "forgot-password", "resend-verification"})
  void oneMailBudgetCoversEveryWayOfAskingAgain(final String first) throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    val existingJobs = jobIds();
    ask(first, email);
    own(existingJobs);
    val afterFirst = jobIds();

    // When
    for (val other : List.of("register", "forgot-password", "resend-verification")) {
      assertEquals(HttpStatus.ACCEPTED.value(), ask(other, email).statusCode());
    }

    // Then
    assertEquals(1, ownedJobs.size() - 1);
    assertEquals(afterFirst, jobIds());
  }

  @Test
  void repeatingRegistrationCannotFloodAnAddress() throws Exception {
    // Given
    val account = users.userById(transactions.nativeUser(UserStatus.ACTIVE)).orElseThrow();
    val existingJobs = jobIds();
    api.register(port, attempt(account.email()));
    val afterFirst = jobIds();

    // When
    val response = api.register(port, attempt(account.email()));
    own(existingJobs);

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    assertEquals(1, ownedJobs.size());
    assertEquals(afterFirst, jobIds());
  }

  @Test
  void racingRegistrationsOfOneAddressAllSucceedAndMakeOneAccount() throws Exception {
    // Given
    val email = fixtures.registration().email();
    val existingJobs = jobIds();
    val start = new CountDownLatch(1);
    val callers = 3;

    // When
    final List<Integer> statuses = new ArrayList<>();
    try (val executor = Executors.newFixedThreadPool(callers)) {
      final List<Future<Integer>> calls = new ArrayList<>();
      for (int caller = 0; caller < callers; caller++) {
        calls.add(
            executor.submit(
                () -> {
                  start.await();
                  return api.register(port, attempt(email)).statusCode();
                }));
      }
      start.countDown();
      for (val call : calls) {
        statuses.add(call.get(30, TimeUnit.SECONDS));
      }
    }
    own(existingJobs);

    // Then
    val accepted = HttpStatus.ACCEPTED.value();
    assertEquals(List.of(accepted, accepted, accepted), statuses);
    assertTrue(users.userByEmail(EmailAddress.of(email)).isPresent());
    workers.worker().tick();
    workers.worker().tick();
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendFinishSignUpCode(eq(email), code.capture(), any());
    verify(delivery, never()).sendEmailVerification(eq(email), anyString(), any());
    assertEquals(
        HttpStatus.NO_CONTENT.value(),
        api.resetPassword(port, email, code.getValue(), IdentityFixtures.PASSWORD).statusCode());
  }

  @Test
  void resettingThePasswordVerifiesAPendingAddress() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    workers.worker().tick();
    val link = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendEmailVerification(eq(email), link.capture(), any());
    val code = resetCodeFor(email);

    // When
    val response = api.resetPassword(port, email, code, OTHER_PASSWORD);

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode(), response.body());
    val user = users.userById(pending.userId()).orElseThrow();
    assertEquals(UserStatus.ACTIVE, user.status());
    assertNotNull(user.emailVerifiedAt());
    assertEquals(HttpStatus.OK.value(), api.login(port, email, OTHER_PASSWORD).statusCode());
    assertEquals(
        HttpStatus.BAD_REQUEST.value(), api.verifyEmail(port, link.getValue()).statusCode());
  }

  @Test
  void resettingThePasswordLeavesASuspendedAccountSuspended() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    val code = resetCodeFor(email);
    transactions
        .tx()
        .executeWithoutResult(
            status -> {
              users.lockUserById(pending.userId());
              users.changeStatus(pending.userId(), UserStatus.DISABLED, Instant.now());
            });

    // When
    api.resetPassword(port, email, code, OTHER_PASSWORD);

    // Then
    val user = users.userById(pending.userId()).orElseThrow();
    assertEquals(UserStatus.DISABLED, user.status());
    assertNull(user.emailVerifiedAt());
  }

  @Test
  void rollbackRemovesUserAndMailJob() {
    // Given
    val account = fixtures.registration();
    val existingJobs = jobIds();
    val userId = new AtomicReference<Long>();

    // When
    val failure =
        assertThrows(IllegalStateException.class, () -> registerAndRollback(account, userId));

    // Then
    assertEquals("rollback registration fixture", failure.getMessage());
    assertNotNull(userId.get());
    assertTrue(users.userById(userId.get()).isEmpty());
    assertEquals(existingJobs, jobIds());
    workers.worker().tick();
    verifyNoInteractions(delivery);
  }

  @Test
  void emailedVerificationTokenEnablesSignIn() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    workers.worker().tick();
    val token = ArgumentCaptor.forClass(String.class);
    verify(delivery)
        .sendEmailVerification(eq(pending.registration().email()), token.capture(), any());

    // When
    val response = api.verifyEmail(port, token.getValue());

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode());
    assertEquals(
        HttpStatus.OK.value(),
        api.login(port, pending.registration().email(), pending.registration().password())
            .statusCode());
  }

  @Test
  void resentLinkReplacesTheOlderOneInTheRequestersLanguage() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    workers.worker().tick();
    val existingJobs = jobIds();

    // When
    val response = api.resendVerification(port, email);
    val added = jobIds();
    added.removeAll(existingJobs);
    ownedJobs.addAll(added);
    workers.worker().tick();

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    val token = ArgumentCaptor.forClass(String.class);
    verify(delivery, times(2)).sendEmailVerification(eq(email), token.capture(), any());
    assertEquals(
        HttpStatus.BAD_REQUEST.value(),
        api.verifyEmail(port, token.getAllValues().getFirst()).statusCode());
    assertEquals(
        HttpStatus.NO_CONTENT.value(),
        api.verifyEmail(port, token.getAllValues().getLast()).statusCode());
  }

  @Test
  void resendForAVerifiedOrUnknownAddressAnswersTheSameAndMailsNothing() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    workers.worker().tick();
    val token = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendEmailVerification(anyString(), token.capture(), any());
    api.verifyEmail(port, token.getValue());
    val existingJobs = jobIds();

    // When
    val verified = api.resendVerification(port, pending.registration().email());
    val unknown = api.resendVerification(port, fixtures.registration().email());

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), verified.statusCode());
    assertEquals(HttpStatus.ACCEPTED.value(), unknown.statusCode());
    assertEquals(existingJobs, jobIds());
  }

  @Test
  void secondResendWithinAMinuteAnswersTheSameAndMailsNothing() throws Exception {
    // Given
    val pending = fixtures.pendingAccount();
    ownedJobs.add(pending.mailJobId());
    val email = pending.registration().email();
    val before = jobIds();
    api.resendVerification(port, email);
    val afterFirst = jobIds();
    val resent = new HashSet<>(afterFirst);
    resent.removeAll(before);
    assertEquals(1, resent.size());
    ownedJobs.addAll(resent);

    // When
    val response = api.resendVerification(port, email);

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    assertEquals(afterFirst, jobIds());
  }

  private void registerAndRollback(
      final IdentityApi.Registration account, final AtomicReference<Long> userId) {
    transactions
        .tx()
        .executeWithoutResult(
            status -> {
              userId.set(
                  register
                      .execute(
                          fixtures.context(),
                          account.email(),
                          account.password(),
                          account.displayName())
                      .orElseThrow());
              throw new IllegalStateException("rollback registration fixture");
            });
  }

  private HttpResponse<String> ask(final String way, final String email) throws Exception {
    return switch (way) {
      case "register" -> api.register(port, attempt(email));
      case "forgot-password" -> api.forgotPassword(port, email);
      default -> api.resendVerification(port, email);
    };
  }

  private static IdentityApi.Registration attempt(final String email) {
    return new IdentityApi.Registration(email, OTHER_PASSWORD, "Somebody else");
  }

  private String resetCodeFor(final String email) throws Exception {
    val existingJobs = jobIds();
    api.forgotPassword(port, email);
    own(existingJobs);
    workers.worker().tick();
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendPasswordResetCode(eq(email), any(), code.capture(), any());
    return code.getValue();
  }

  private void own(final Set<Long> existingJobs) {
    val added = jobIds();
    added.removeAll(existingJobs);
    ownedJobs.addAll(added);
  }

  private static Map<String, List<String>> comparable(final HttpResponse<String> response) {
    val headers = new TreeMap<>(response.headers().map());
    headers.keySet().removeAll(Set.of("x-correlation-id", "date"));
    return headers;
  }

  private Set<Long> jobIds() {
    return mailJobs.findAll().stream()
        .map(IdentityMailJobEntity::getId)
        .collect(Collectors.toCollection(HashSet::new));
  }

  private List<AuditEventRecord> auditRecords(final AuditEventFilter filter) {
    val events = new ArrayList<AuditEventRecord>();
    String after = null;
    do {
      val page = auditEvents.page(filter, after, 50);
      events.addAll(page.items());
      after = page.nextCursor();
    } while (after != null);
    return events;
  }
}
