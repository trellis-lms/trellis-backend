package io.trellis.identity.web.rest.dto.authorization;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of role grants; pass {@code nextCursor} as {@code after} to get the next one. */
public record RoleGrantPage(
    @NotNull List<RoleGrantView> items, String nextCursor, @NotNull boolean hasNext) {}
