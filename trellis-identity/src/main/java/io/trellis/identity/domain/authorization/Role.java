package io.trellis.identity.domain.authorization;

import java.time.Instant;

public record Role(Long id, String tenantId, String name, String description, Instant createdAt) {}
