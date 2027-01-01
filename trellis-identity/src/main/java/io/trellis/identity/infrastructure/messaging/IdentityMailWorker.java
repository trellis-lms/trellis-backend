package io.trellis.identity.infrastructure.messaging;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.MailAvailability;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.usecase.mail.ClaimIdentityMailUseCase;
import io.trellis.identity.application.usecase.mail.CompleteIdentityMailUseCase;
import io.trellis.identity.application.usecase.mail.FailUndeliveredIdentityMailUseCase;
import io.trellis.identity.application.usecase.mail.GetOldestIdentityMailWaitUseCase;
import io.trellis.identity.application.view.IdentityMail;
import io.trellis.identity.application.view.IdentityMailClaim;
import io.trellis.identity.application.view.IdentityMailKind;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    prefix = "trellis.identity.mail",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
@Slf4j
public class IdentityMailWorker {
  private static final String COMPONENT = "identity-mail";
  private static final String METRIC = "trellis.identity.mail";
  private static final String OUTCOME = "outcome";
  // A whole class registering at once must not wait a poll per mail; the bound keeps one tick short
  // for the other jobs sharing the scheduler.
  private static final int MAX_PER_TICK = 20;
  private final ClaimIdentityMailUseCase claimIdentityMailUseCase;
  private final CompleteIdentityMailUseCase completeIdentityMailUseCase;
  private final FailUndeliveredIdentityMailUseCase failUndeliveredIdentityMailUseCase;
  private final IdentityMailDelivery identityMailDelivery;
  private final IdentityMailCipher identityMailCipher;
  private final GetOldestIdentityMailWaitUseCase getOldestIdentityMailWaitUseCase;
  private final IdentityMailBacklog identityMailBacklog;
  private final MailAvailability mailAvailability;
  private final Clock clock;
  private final MeterRegistry meterRegistry;

  @Scheduled(fixedDelayString = "${trellis.identity.mail.poll-interval:PT5S}")
  public void tick() {
    reportUndelivered();
    identityMailBacklog.record(
        getOldestIdentityMailWaitUseCase.execute(RequestContext.system(COMPONENT, clock)));
    // Without a server an attempt would only use one of a mail's tries up.
    if (!mailAvailability.isMailAvailable()) {
      return;
    }

    int sent = 0;
    while (sent < MAX_PER_TICK && deliverNext()) {
      sent++;
    }
  }

  private void reportUndelivered() {
    final int failed =
        failUndeliveredIdentityMailUseCase.execute(RequestContext.system(COMPONENT, clock));
    // Incremented by zero too, so the series exists for an alert before the first failure.
    meterRegistry.counter(METRIC, OUTCOME, "failed").increment(failed);
    if (failed > 0) {
      log.error("Gave up on {} account mails; see the Email section of the operator guide", failed);
    }
  }

  /** False when there is nothing due, or the send failed and the server should be left alone. */
  private boolean deliverNext() {
    final Optional<IdentityMailClaim> claimed =
        claimIdentityMailUseCase.execute(RequestContext.system(COMPONENT, clock));
    if (claimed.isEmpty()) {
      return false;
    }
    final IdentityMailClaim job = claimed.orElseThrow();
    try {
      send(identityMailCipher.decrypt(job.keyVersion(), job.payload()));
      completeIdentityMailUseCase.execute(RequestContext.system(COMPONENT, clock), job);
      meterRegistry.counter(METRIC, OUTCOME, "sent").increment();
      return true;
    } catch (RuntimeException failure) {
      // Exception messages may include mail addresses or bodies. Only the class is safe to record.
      meterRegistry.counter(METRIC, OUTCOME, "retry").increment();
      log.warn(
          "Account mail attempt failed: job={} attempt={} cause={}",
          job.id(),
          job.attempt(),
          failure.getClass().getSimpleName());
      return false;
    }
  }

  private void send(final IdentityMail mail) {
    final Locale locale =
        mail.language() == null ? Locale.ENGLISH : Locale.forLanguageTag(mail.language());
    switch (mail.type()) {
      case VERIFY_EMAIL ->
          identityMailDelivery.sendEmailVerification(mail.email(), mail.secret(), locale);

      case VERIFY_NEW_EMAIL ->
          identityMailDelivery.sendEmailChangeVerification(mail.email(), mail.secret(), locale);

      case RESET_PASSWORD ->
          identityMailDelivery.sendPasswordResetCode(
              mail.email(), mail.displayName(), mail.secret(), locale);

      case FINISH_SIGN_UP ->
          identityMailDelivery.sendFinishSignUpCode(mail.email(), mail.secret(), locale);

      case PASSWORD_SET ->
          identityMailDelivery.sendPasswordSetNotice(
              mail.email(), mail.displayName(), mail.secret(), locale);

      case ACCOUNT_EXISTS, ACCOUNT_EXISTS_GOOGLE ->
          identityMailDelivery.sendAccountExistsNotice(
              mail.email(),
              mail.displayName(),
              mail.type() == IdentityMailKind.ACCOUNT_EXISTS_GOOGLE,
              mail.secret(),
              locale);
    }
  }
}
