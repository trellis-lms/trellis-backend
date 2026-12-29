package io.trellis.identity.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.mailsettings.GetMailSettingsUseCase;
import io.trellis.identity.application.usecase.mailsettings.MailSettingsForm;
import io.trellis.identity.application.usecase.mailsettings.SaveMailSettingsUseCase;
import io.trellis.identity.application.usecase.mailsettings.TestMailSettingsUseCase;
import io.trellis.identity.application.view.MailSettingsView;
import io.trellis.identity.application.view.MailTestResult;
import io.trellis.identity.web.rest.dto.mailsettings.MailSettingsRequest;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The mail server account mail goes through, for administrators. */
@RestController
@RequestMapping("/api/admin/mail-settings")
@RequiredArgsConstructor
class AdminMailSettingsController {
  private final GetMailSettingsUseCase getSettings;
  private final SaveMailSettingsUseCase saveSettings;
  private final TestMailSettingsUseCase testSettings;

  @GetMapping
  public ResponseEntity<MailSettingsView> getMailSettings(final RequestContext ctx) {
    return withETag(getSettings.execute(ctx));
  }

  @PutMapping
  @RateLimited(policy = IdentityRateLimitPolicies.USER_ADMIN)
  public ResponseEntity<MailSettingsView> saveMailSettings(
      final RequestContext ctx,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final MailSettingsRequest request) {
    final long expected =
        VersionETags.parse(ifMatch, IdentityErrorCode.MAIL_SETTINGS_INVALID_PRECONDITION);
    return withETag(saveSettings.execute(ctx, form(request), expected));
  }

  /** Sends to the caller's own address; the request names no recipient. */
  @PostMapping("/test")
  @RateLimited(policy = IdentityRateLimitPolicies.MAIL_TEST)
  public MailTestResult testMailSettings(
      final RequestContext ctx, @Valid @RequestBody final MailSettingsRequest request) {
    return testSettings.execute(ctx, form(request));
  }

  private static MailSettingsForm form(final MailSettingsRequest request) {
    return new MailSettingsForm(
        request.host(),
        request.port(),
        request.security(),
        request.username(),
        request.password(),
        request.fromName(),
        request.fromAddress());
  }

  private static ResponseEntity<MailSettingsView> withETag(final MailSettingsView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
