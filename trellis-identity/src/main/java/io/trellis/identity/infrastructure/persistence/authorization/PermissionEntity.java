package io.trellis.identity.infrastructure.persistence.authorization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A permission that exists. Rows are written only by Liquibase, never by the application. */
@Entity
@Table(name = "permission")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PermissionEntity {
  @Id
  @Column(name = "code")
  private String code;

  @Column(name = "module")
  private String module;
}
