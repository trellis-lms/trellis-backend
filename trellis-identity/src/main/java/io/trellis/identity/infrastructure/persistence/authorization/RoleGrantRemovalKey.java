package io.trellis.identity.infrastructure.persistence.authorization;

import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public record RoleGrantRemovalKey(Long userId, Long roleId) implements Serializable {}
