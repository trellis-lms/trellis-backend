package io.trellis.app.support;

import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.springframework.jdbc.core.simple.JdbcClient;

@RequiredArgsConstructor
public class RoleFixtures {
  public static final String ADMINISTRATOR_ROLE = "platform-admin";
  public static final String READER_ROLE = "learner";
  private final JdbcClient jdbc;
  private final RoleGrantStore grants;
  private final IdentityFixtures transactions;
  private final Clock clock;

  public RoleGrant globalReader(final String subject) {
    return readerUntil(subject, null);
  }

  public RoleGrant readerUntil(final String subject, final Instant expiry) {
    return grant(subject, READER_ROLE, expiry);
  }

  public RoleGrant globalAdministrator(final String subject) {
    return grant(subject, ADMINISTRATOR_ROLE, null);
  }

  private RoleGrant grant(final String subject, final String role, final Instant expiry) {
    return transactions
        .tx()
        .execute(
            status ->
                grants.grant(
                    GrantSubjectType.USER,
                    subject,
                    role,
                    ResourceScope.global(),
                    clock.instant(),
                    "role-test-fixture",
                    expiry));
  }

  // No tenant-role creation port exists; deliberately bypass global-role lookup to seed this
  // boundary.
  public String tenantRole(final String subject) {
    val name = "tenant-" + UUID.randomUUID();
    val role =
        jdbc.sql(
                "INSERT INTO role(tenant_id,name,created_at) VALUES('tenant-one',:name,CURRENT_TIMESTAMP) RETURNING id")
            .param("name", name)
            .query(Long.class)
            .single();
    jdbc.sql("INSERT INTO role_permission(role_id,permission) VALUES(:id,'course:manage')")
        .param("id", role)
        .update();
    jdbc.sql(
            "INSERT INTO role_grant(subject_type,subject_id,role_id,scope_type,scope_id,granted_at,granted_by) VALUES('USER',:subject,:role,'*','*',CURRENT_TIMESTAMP,'fixture')")
        .param("subject", subject)
        .param("role", role)
        .update();
    return name;
  }
}
