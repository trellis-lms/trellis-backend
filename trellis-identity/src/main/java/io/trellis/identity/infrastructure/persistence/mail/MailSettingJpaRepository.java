package io.trellis.identity.infrastructure.persistence.mail;

import io.trellis.identity.domain.mail.MailTestOutcome;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code mail_setting} (ADR 0004). */
public interface MailSettingJpaRepository extends JpaRepository<MailSettingEntity, Short> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO mail_setting
                 (id, host, port, security, username, password_key_id, password_nonce, password_ciphertext, password_changed_at, from_name, from_address, version, updated_at, updated_by, last_test_at, last_test_outcome)
          VALUES (1, :#{#row.host}, :#{#row.port}, :#{#row.security.name()}, :#{#row.username}, :#{#row.passwordKeyId}, :#{#row.passwordNonce}, :#{#row.passwordCiphertext}, :#{#row.passwordChangedAt}, :#{#row.fromName}, :#{#row.fromAddress}, :#{#row.version}, :#{#row.updatedAt}, :#{#row.updatedBy}, :#{#row.lastTestAt}, :#{#row.lastTestOutcome?.name()})
          ON CONFLICT (id) DO NOTHING
          """,
      nativeQuery = true)
  int insertIfAbsent(@Param("row") MailSettingEntity row);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE mail_setting
             SET host = :#{#row.host},
                 port = :#{#row.port},
                 security = :#{#row.security.name()},
                 username = :#{#row.username},
                 password_key_id = :#{#row.passwordKeyId},
                 password_nonce = :#{#row.passwordNonce},
                 password_ciphertext = :#{#row.passwordCiphertext},
                 password_changed_at = :#{#row.passwordChangedAt},
                 from_name = :#{#row.fromName},
                 from_address = :#{#row.fromAddress},
                 version = :#{#row.version},
                 updated_at = :#{#row.updatedAt},
                 updated_by = :#{#row.updatedBy},
                 last_test_at = :#{#row.lastTestAt},
                 last_test_outcome = :#{#row.lastTestOutcome?.name()}
           WHERE id = 1 AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateVersion(
      @Param("row") MailSettingEntity row, @Param("expectedVersion") long expectedVersion);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE mail_setting
             SET last_test_at = :testedAt,
                 last_test_outcome = :#{#outcome.name()}
           WHERE id = 1 AND version = :version
          """,
      nativeQuery = true)
  void recordTest(
      @Param("version") long version,
      @Param("testedAt") Instant testedAt,
      @Param("outcome") MailTestOutcome outcome);
}
