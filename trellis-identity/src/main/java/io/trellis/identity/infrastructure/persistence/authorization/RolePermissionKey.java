package io.trellis.identity.infrastructure.persistence.authorization;

import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public record RolePermissionKey(Long roleId, String permission) implements Serializable {}
