package io.trellis.identity.web.rest.dto.useradmin;

import jakarta.validation.constraints.NotNull;

/** How many live sessions an administrator's request ended. */
public record RevokedSessionsView(@NotNull int revokedCount) {}
