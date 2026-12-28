package io.trellis.identity.web.rest.dto.oauth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The account password that proves a link request may be completed. */
public record OAuthLinkRequest(
    @NotNull @Size(max = OAuthFields.LINK_TOKEN_MAX) @Pattern(regexp = OAuthFields.LINK_TOKEN)
        String linkToken,
    @NotBlank @Size(max = OAuthFields.PASSWORD_MAX) String password) {

  /** Leaves the token and password out of any log line. */
  @Override
  public String toString() {
    return "OAuthLinkRequest[]";
  }
}
