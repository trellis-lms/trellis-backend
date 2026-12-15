package io.trellis.identity.web.rest.dto.useradmin;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of an account's sessions; pass {@code nextCursor} as {@code after}. */
public record AdminUserSessionPage(
    @NotNull List<AdminUserSessionView> items, String nextCursor, @NotNull boolean hasNext) {}
