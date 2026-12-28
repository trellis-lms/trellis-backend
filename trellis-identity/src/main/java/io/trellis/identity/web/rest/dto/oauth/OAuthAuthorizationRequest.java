package io.trellis.identity.web.rest.dto.oauth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** What the BFF asks an authorization URL for; it keeps the state, nonce and verifier itself. */
public record OAuthAuthorizationRequest(
    @NotBlank @Size(max = OAuthFields.REDIRECT_URI_MAX) String redirectUri,
    @NotNull @Pattern(regexp = OAuthFields.RANDOM_VALUE) String state,
    @NotNull @Pattern(regexp = OAuthFields.RANDOM_VALUE) String nonce,
    @NotNull @Pattern(regexp = OAuthFields.CODE_CHALLENGE) String codeChallenge) {}
