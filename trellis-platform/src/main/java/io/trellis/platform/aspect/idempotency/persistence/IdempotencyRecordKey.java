package io.trellis.platform.aspect.idempotency.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public record IdempotencyRecordKey(String scope, @Column(name = "idem_key") String key)
    implements Serializable {}
