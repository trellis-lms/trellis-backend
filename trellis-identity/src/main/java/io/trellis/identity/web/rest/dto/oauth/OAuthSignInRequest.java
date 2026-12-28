package io.trellis.identity.web.rest.dto.oauth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The provider's answer, with the values the BFF kept for it. */
public record OAuthSignInRequest(
    @NotNull @Size(max = OAuthFields.CODE_MAX) @Pattern(regexp = OAuthFields.CODE) String code,
    @NotNull @Pattern(regexp = OAuthFields.CODE_VERIFIER) String codeVerifier,
    @NotNull @Pattern(regexp = OAuthFields.RANDOM_VALUE) String nonce,
    @NotBlank @Size(max = OAuthFields.REDIRECT_URI_MAX) String redirectUri) {

  /** Leaves the code and verifier out of any log line. */
  @Override
  public String toString() {
    return "OAuthSignInRequest[redirectUri=" + redirectUri + "]";
  }
}
