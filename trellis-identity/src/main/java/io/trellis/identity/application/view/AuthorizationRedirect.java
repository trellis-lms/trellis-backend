package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;

/** Where the browser goes to sign in; it carries no secret. */
public record AuthorizationRedirect(@NotNull String authorizationUrl) {}
