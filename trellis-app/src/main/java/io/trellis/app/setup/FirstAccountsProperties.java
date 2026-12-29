package io.trellis.app.setup;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/**
 * The accounts a new server starts with. A blank address skips that account; a password is only
 * needed while the account does not exist yet.
 */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
public final class FirstAccountsProperties {
  @Value("${trellis.setup.first-accounts.admin.email:}")
  private String adminEmail;

  @Value("${trellis.setup.first-accounts.admin.password:}")
  private String adminPassword;

  @Value("${trellis.setup.first-accounts.teacher.email:}")
  private String teacherEmail;

  @Value("${trellis.setup.first-accounts.teacher.password:}")
  private String teacherPassword;

  @Value("${trellis.setup.first-accounts.student.email:}")
  private String studentEmail;

  @Value("${trellis.setup.first-accounts.student.password:}")
  private String studentPassword;
}
