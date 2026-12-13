package io.trellis.app.platform.dto.audit;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Keyset page of audit events. */
public record AuditEventPage(
    @NotNull List<AuditEventView> items, String nextCursor, @NotNull boolean hasNext) {}
