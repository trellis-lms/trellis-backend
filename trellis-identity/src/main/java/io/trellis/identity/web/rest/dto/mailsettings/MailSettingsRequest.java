package io.trellis.identity.web.rest.dto.mailsettings;

import io.trellis.identity.api.dto.MailSettingsLimits;
import io.trellis.identity.domain.mail.MailSecurity;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The mail server form. The password is write-only; omit it to keep the stored one. */
public record MailSettingsRequest(
    @NotBlank @Size(max = MailSettingsLimits.HOST_MAX_LENGTH) String host,
    @NotNull @Min(1) @Max(65_535) Integer port,
    @NotNull MailSecurity security,
    @Size(max = MailSettingsLimits.USERNAME_MAX_LENGTH) String username,
    @Size(max = MailSettingsLimits.PASSWORD_MAX_LENGTH) String password,
    @NotBlank
        @Size(max = MailSettingsLimits.FROM_NAME_MAX_LENGTH)
        @Pattern(regexp = "[^\\p{Cntrl}]*")
        String fromName,
    @NotBlank @Email @Size(max = MailSettingsLimits.FROM_ADDRESS_MAX_LENGTH) String fromAddress) {
  @Override
  public String toString() {
    return "MailSettingsRequest[password=***]";
  }
}
