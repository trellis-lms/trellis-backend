package io.trellis.app.setup;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.FirstAccountProvisioning;
import io.trellis.identity.api.FirstAccountProvisioning.Outcome;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Creates the configured first accounts. It logs addresses and outcomes, never a password. */
@Component
@RequiredArgsConstructor
public class FirstAccounts {
  private static final Logger log = LoggerFactory.getLogger(FirstAccounts.class);
  private static final String ACTOR = "deploy:first-accounts";

  // A teacher is also a learner and a student is only that: sign-up's default role covers both.
  private static final List<String> ADMINISTRATOR_ROLES =
      List.of("platform-admin", "notification-admin");
  private static final List<String> TEACHER_ROLES = List.of("instructor");
  private static final List<String> STUDENT_ROLES = List.of();

  private final FirstAccountsProperties properties;
  private final FirstAccountProvisioning provisioning;
  private final Clock clock;

  /** False when a configured account could not be created. */
  public boolean create() {
    final boolean admin =
        create(properties.adminEmail(), properties.adminPassword(), ADMINISTRATOR_ROLES);
    final boolean teacher =
        create(properties.teacherEmail(), properties.teacherPassword(), TEACHER_ROLES);
    final boolean student =
        create(properties.studentEmail(), properties.studentPassword(), STUDENT_ROLES);
    return admin && teacher && student;
  }

  private boolean create(final String address, final String password, final List<String> roles) {
    if (address == null || address.isBlank()) {
      return true;
    }
    final Outcome outcome =
        provisioning.create(RequestContext.system(ACTOR, clock), address.strip(), password, roles);
    log.info("Setup: first account {}: {}", address.strip(), outcome);
    return outcome != Outcome.PASSWORD_REFUSED;
  }
}
