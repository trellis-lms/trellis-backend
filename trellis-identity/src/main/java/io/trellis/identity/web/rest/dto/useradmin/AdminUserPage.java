package io.trellis.identity.web.rest.dto.useradmin;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of accounts; pass {@code nextCursor} as {@code after} to get the next one. */
public record AdminUserPage(
    @NotNull List<AdminUserView> items, String nextCursor, @NotNull boolean hasNext) {}
