package io.trellis.identity.infrastructure.persistence.mail;

import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.MailTestOutcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Singleton row of {@code mail_setting} ({@code id = 1}). */
@Entity
@Table(name = "mail_setting")
@Getter
@Setter
@NoArgsConstructor
public class MailSettingEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Short id;

  @Column(name = "host", nullable = false, length = 253)
  private String host;

  @Column(name = "port", nullable = false)
  private int port;

  @Enumerated(EnumType.STRING)
  @Column(name = "security", nullable = false, length = 8)
  private MailSecurity security;

  @Column(name = "username", length = 254)
  private String username;

  @Column(name = "password_key_id", length = 64)
  private String passwordKeyId;

  @Column(name = "password_nonce")
  private byte[] passwordNonce;

  @Column(name = "password_ciphertext")
  private byte[] passwordCiphertext;

  @Column(name = "password_changed_at")
  private Instant passwordChangedAt;

  @Column(name = "from_name", nullable = false, length = 100)
  private String fromName;

  @Column(name = "from_address", nullable = false, length = 254)
  private String fromAddress;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "updated_by")
  private Long updatedBy;

  @Column(name = "last_test_at")
  private Instant lastTestAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "last_test_outcome", length = 24)
  private MailTestOutcome lastTestOutcome;
}
