package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.SqlStatementCapture;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.infrastructure.persistence.user.UserCredentialJpaRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;

@SecurityTestContext
@RequiredArgsConstructor
class LongIdentityPersistenceTest {
  private final IdentityFixtures fixtures;
  private final UserCredentialJpaRepository credentials;

  @Test
  void shouldInsertGeneratedUserAndSharedKeyPasswordWithoutMergeLookups() {
    // Given
    val statements = new ArrayList<String>();

    // When
    val userId = createUserAndCaptureSql(statements);

    // Then
    assertTrue(userId > 0);
    assertTrue(statements.stream().anyMatch(sql -> sql.startsWith("insert into users ")));
    assertTrue(statements.stream().anyMatch(sql -> sql.startsWith("insert into user_credential ")));
    assertFalse(
        statements.stream()
            .anyMatch(
                sql ->
                    sql.startsWith("select ")
                        && (sql.contains(" from users ")
                            || sql.contains(" from user_credential "))));
    val credential = credentials.findById(userId).orElseThrow();
    assertEquals(userId, credential.getUserId());
    assertFalse(credential.isNew());
  }

  private Long createUserAndCaptureSql(final List<String> statements) {
    SqlStatementCapture.start(statements);
    try {
      return fixtures.nativeUser(UserStatus.ACTIVE);
    } finally {
      SqlStatementCapture.stop();
    }
  }
}
