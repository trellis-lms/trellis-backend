package io.trellis.identity.web.rest.dto.useradmin;

import io.trellis.identity.application.view.AccountDeletion;
import jakarta.validation.constraints.NotNull;

/** What deleting an account did. */
public record DeletedUserView(@NotNull AccountDeletion outcome) {}
