package io.trellis.identity.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.port.SignInProvider.AuthorizationRequest;
import io.trellis.identity.application.port.SignInProvider.CodeExchange;
import io.trellis.identity.application.usecase.authentication.LoginUseCase;
import io.trellis.identity.application.usecase.authentication.LogoutUseCase;
import io.trellis.identity.application.usecase.authentication.RefreshSessionUseCase;
import io.trellis.identity.application.usecase.authentication.ReplaceTemporaryPasswordUseCase;
import io.trellis.identity.application.usecase.oauth.LinkOAuthIdentityUseCase;
import io.trellis.identity.application.usecase.oauth.OAuthSignInUseCase;
import io.trellis.identity.application.usecase.oauth.StartOAuthSignInUseCase;
import io.trellis.identity.application.usecase.password.ForgotPasswordUseCase;
import io.trellis.identity.application.usecase.password.ResetPasswordUseCase;
import io.trellis.identity.application.usecase.profile.GetCurrentUserUseCase;
import io.trellis.identity.application.usecase.registration.RegisterUseCase;
import io.trellis.identity.application.usecase.registration.ResendVerificationUseCase;
import io.trellis.identity.application.usecase.registration.VerifyEmailUseCase;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.application.view.AuthenticatedUser;
import io.trellis.identity.application.view.AuthorizationRedirect;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.web.rest.dto.authentication.LoginRequest;
import io.trellis.identity.web.rest.dto.authentication.LogoutRequest;
import io.trellis.identity.web.rest.dto.authentication.RefreshRequest;
import io.trellis.identity.web.rest.dto.oauth.OAuthAuthorizationRequest;
import io.trellis.identity.web.rest.dto.oauth.OAuthLinkRequest;
import io.trellis.identity.web.rest.dto.oauth.OAuthSignInRequest;
import io.trellis.identity.web.rest.dto.password.ForgotPasswordRequest;
import io.trellis.identity.web.rest.dto.password.ResetPasswordRequest;
import io.trellis.identity.web.rest.dto.password.TemporaryPasswordRequest;
import io.trellis.identity.web.rest.dto.registration.ActionTokenRequest;
import io.trellis.identity.web.rest.dto.registration.RegisterRequest;
import io.trellis.identity.web.rest.dto.registration.ResendVerificationRequest;
import io.trellis.platform.security.jwt.ActorJwtAuthenticationToken;
import io.trellis.platform.web.context.ClientUserAgent;
import io.trellis.platform.web.security.ClientAddress;
import io.trellis.platform.web.security.PublicEndpoint;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST edge for native user flows; Keycloak continues through Authorization Code + PKCE.
 *
 * <p>One use case per endpoint: the controller picks the collaborator and passes the request
 * through, and holds no rule of its own.
 *
 * <p>The {@code /oauth} routes are direct Google sign-in for the BFF (ADR 0025). They are limited
 * per client address by the HTTP edge, as sign-in is; a link attempt also draws on the sign-in
 * quota of its account.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
class AuthController {
  private static final String EMAIL_CLAIM = "email";
  private static final String NAME_CLAIM = "name";

  private final LoginUseCase signIn;
  private final ReplaceTemporaryPasswordUseCase replaceTemporaryPassword;
  private final RegisterUseCase registerUser;
  private final VerifyEmailUseCase verifyEmail;
  private final ResendVerificationUseCase resendVerificationLink;
  private final ForgotPasswordUseCase requestPasswordReset;
  private final ResetPasswordUseCase resetPassword;
  private final RefreshSessionUseCase refreshSession;
  private final LogoutUseCase signOut;
  private final GetCurrentUserUseCase getCurrentUser;
  private final StartOAuthSignInUseCase startOAuthSignIn;
  private final OAuthSignInUseCase oauthSignIn;
  private final LinkOAuthIdentityUseCase linkOAuthIdentity;

  @PublicEndpoint
  @PostMapping("/login")
  @RateLimited(policy = IdentityRateLimitPolicies.LOGIN, key = "#request.email")
  public AuthTokens login(
      final RequestContext ctx,
      final ClientAddress clientAddress,
      final ClientUserAgent userAgent,
      @Valid @RequestBody final LoginRequest request) {
    return signIn
        .execute(
            ctx,
            request.email(),
            request.password(),
            SessionClientMetadata.of(clientAddress.value(), userAgent.value()))
        .tokens();
  }

  @PublicEndpoint
  @PostMapping("/temporary-password")
  @RateLimited(policy = IdentityRateLimitPolicies.LOGIN, key = "#request.email")
  public AuthTokens temporaryPassword(
      final RequestContext ctx,
      final ClientAddress clientAddress,
      final ClientUserAgent userAgent,
      @Valid @RequestBody final TemporaryPasswordRequest request) {
    return replaceTemporaryPassword
        .execute(
            ctx,
            request.email(),
            request.currentPassword(),
            request.newPassword(),
            SessionClientMetadata.of(clientAddress.value(), userAgent.value()))
        .tokens();
  }

  @PublicEndpoint
  @PostMapping("/register")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @RateLimited(policy = IdentityRateLimitPolicies.REGISTER, key = "#request.email")
  public void register(RequestContext ctx, @Valid @RequestBody RegisterRequest request) {
    registerUser.execute(ctx, request.email(), request.password(), request.displayName());
  }

  @PublicEndpoint
  @PostMapping("/verify-email")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void verifyEmail(RequestContext ctx, @Valid @RequestBody ActionTokenRequest request) {
    verifyEmail.execute(ctx, request.token());
  }

  @PublicEndpoint
  @PostMapping("/resend-verification")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @RateLimited(
      policy = IdentityRateLimitPolicies.ACCOUNT_MAIL,
      key = "#request.email",
      onExceeded = RateLimited.OnExceeded.SKIP_VOID)
  public void resendVerification(
      RequestContext ctx, @Valid @RequestBody ResendVerificationRequest request) {
    resendVerificationLink.execute(ctx, request.email());
  }

  @PublicEndpoint
  @PostMapping("/forgot-password")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @RateLimited(
      policy = IdentityRateLimitPolicies.ACCOUNT_MAIL,
      key = "#request.email",
      onExceeded = RateLimited.OnExceeded.SKIP_VOID)
  public void forgotPassword(
      RequestContext ctx, @Valid @RequestBody ForgotPasswordRequest request) {
    requestPasswordReset.execute(ctx, request.email());
  }

  @PublicEndpoint
  @PostMapping("/reset-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @RateLimited(policy = IdentityRateLimitPolicies.RESET, key = "#request.email")
  public void resetPassword(RequestContext ctx, @Valid @RequestBody ResetPasswordRequest request) {
    resetPassword.execute(ctx, request.email(), request.code(), request.newPassword());
  }

  @PublicEndpoint
  @PostMapping("/refresh")
  AuthTokens refresh(RequestContext ctx, @Valid @RequestBody RefreshRequest request) {
    return refreshSession.execute(ctx, request.refreshToken()).tokens();
  }

  @PublicEndpoint
  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void logout(RequestContext ctx, @Valid @RequestBody LogoutRequest request) {
    signOut.execute(ctx, request.refreshToken());
  }

  @GetMapping("/me")
  AuthenticatedUser me(RequestContext ctx, Authentication authentication) {
    if (authentication instanceof ActorJwtAuthenticationToken jwt) {
      return getCurrentUser.execute(
          ctx,
          jwt.getToken().getClaimAsString(EMAIL_CLAIM),
          jwt.getToken().getClaimAsString(NAME_CLAIM));
    }
    return getCurrentUser.execute(ctx, null, null);
  }

  @PublicEndpoint
  @PostMapping("/oauth/authorization")
  AuthorizationRedirect oauthAuthorization(
      final RequestContext ctx, @Valid @RequestBody final OAuthAuthorizationRequest request) {
    return startOAuthSignIn.execute(
        ctx,
        new AuthorizationRequest(
            request.redirectUri(), request.state(), request.nonce(), request.codeChallenge()));
  }

  @PublicEndpoint
  @PostMapping("/oauth/sign-in")
  AuthTokens oauthSignIn(
      final RequestContext ctx,
      final ClientAddress clientAddress,
      final ClientUserAgent userAgent,
      @Valid @RequestBody final OAuthSignInRequest request) {
    return oauthSignIn
        .execute(
            ctx,
            new CodeExchange(
                request.code(), request.codeVerifier(), request.nonce(), request.redirectUri()),
            SessionClientMetadata.of(clientAddress.value(), userAgent.value()))
        .tokens();
  }

  @PublicEndpoint
  @PostMapping("/oauth/link")
  AuthTokens oauthLink(
      final RequestContext ctx,
      final ClientAddress clientAddress,
      final ClientUserAgent userAgent,
      @Valid @RequestBody final OAuthLinkRequest request) {
    return linkOAuthIdentity
        .execute(
            ctx,
            request.linkToken(),
            request.password(),
            SessionClientMetadata.of(clientAddress.value(), userAgent.value()))
        .tokens();
  }
}
