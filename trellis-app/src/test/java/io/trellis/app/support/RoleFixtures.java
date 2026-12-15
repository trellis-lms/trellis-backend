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

  public RoleGrant globalReader(final Long subject) {
    return readerUntil(subject, null);
  }

  public RoleGrant readerUntil(final Long subject, final Instant expiry) {
    return grant(subject, READER_ROLE, expiry);
  }

  public RoleGrant globalAdministrator(final Long subject) {
    return grant(subject, ADMINISTRATOR_ROLE, null);
  }

  public RoleGrant globalAuditReader(final Long subject) {
    val role = "audit-reader-" + UUID.randomUUID();
    // There is no role-definition use case; create a read-only operator role for the permission
    // boundary.
    val roleId =
        jdbc.sql("INSERT INTO role(name,created_at) VALUES(:name,CURRENT_TIMESTAMP) RETURNING id")
            .param("name", role)
            .query(Long.class)
            .single();
    jdbc.sql("INSERT INTO role_permission(role_id,permission) VALUES(:id,'platform.audit:read')")
        .param("id", roleId)
        .update();
    return grant(subject, role, null);
  }

  private RoleGrant grant(final Long subject, final String role, final Instant expiry) {
    return transactions
        .tx()
        .execute(
            status ->
                grants.grant(
                    subject,
                    GrantSubjectType.USER,
                    role,
                    ResourceScope.global(),
                    clock.instant(),
                    "role-test-fixture",
                    expiry));
  }

  // No tenant-role creation port exists; deliberately bypass global-role lookup to seed this
  // boundary.
  public String tenantRole(final Long subject) {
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
            "INSERT INTO role_grant(user_id,role_id,scope_type,scope_id,granted_at,granted_by) VALUES(:subject,:role,'*','*',CURRENT_TIMESTAMP,'fixture')")
        .param("subject", subject)
        .param("role", role)
        .update();
    return name;
  }
}
