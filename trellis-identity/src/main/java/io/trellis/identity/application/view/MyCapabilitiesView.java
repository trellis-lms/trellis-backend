package io.trellis.identity.application.view;

import io.trellis.platform.security.authz.ResourceRelationship;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Effective capabilities of the current caller at one canonical resource scope. */
public record MyCapabilitiesView(
    @NotNull String scope,
    @NotNull List<String> permissions,
    @NotNull ResourceRelationship relationship) {}
