package io.trellis.identity.infrastructure.client;

import io.trellis.identity.GoogleSignInProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.SignInProvider;
import io.trellis.identity.application.view.ProviderIdentity;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Google as an OpenID provider, over Spring Security's code exchange and Nimbus token verification.
 * Failures carry no cause and no provider detail: a provider response can echo the code or a token.
 */
@Slf4j
@Component
class GoogleSignInProvider implements SignInProvider {
  private static final String REGISTRATION_ID = "google";

  /** Google documents both spellings of its issuer (OpenID Connect discovery). */
  private static final String GOOGLE_ISSUER = "https://accounts.google.com";

  private static final String GOOGLE_ISSUER_WITHOUT_SCHEME = "accounts.google.com";

  private static final String PROMPT = "prompt";
  private static final String SELECT_ACCOUNT = "select_account";
  private static final String CHALLENGE_METHOD = "S256";
  private static final String AUTHORIZED_PARTY = "azp";

  /** The authorization request of a code exchange needs a state; the BFF has already checked it. */
  private static final String UNUSED_STATE = "unused";

  /** The errors that mean this code or verifier is refused; anything else is not the caller's. */
  private static final Set<String> REFUSED_GRANT =
      Set.of(OAuth2ErrorCodes.INVALID_GRANT, OAuth2ErrorCodes.INVALID_REQUEST);

  private final GoogleSignInProperties properties;
  private final Set<String> issuers;
  private final RestClientAuthorizationCodeTokenResponseClient tokenClient;
  private final ClientHttpRequestFactory requestFactory;
  private volatile JwtDecoder idTokenDecoder;

  GoogleSignInProvider(final GoogleSignInProperties properties) {
    this.properties = properties;
    this.issuers =
        GOOGLE_ISSUER.equals(properties.issuerUri())
            ? Set.of(GOOGLE_ISSUER, GOOGLE_ISSUER_WITHOUT_SCHEME)
            : Set.of(properties.issuerUri());
    this.requestFactory = requestFactory(properties);
    this.tokenClient = tokenClient(requestFactory);
  }

  @Override
  public Set<String> issuers() {
    return issuers;
  }

  @Override
  public boolean allowsRedirectUri(final String redirectUri) {
    return properties.redirectUris().contains(redirectUri);
  }

  @Override
  public URI authorizationUrl(final AuthorizationRequest request) {
    final String url =
        OAuth2AuthorizationRequest.authorizationCode()
            .authorizationUri(properties.authorizationUri().toString())
            .clientId(properties.clientId())
            .redirectUri(request.redirectUri())
            .scopes(
                new LinkedHashSet<>(
                    List.of(OidcScopes.OPENID, OidcScopes.EMAIL, OidcScopes.PROFILE)))
            .state(request.state())
            .additionalParameters(
                Map.of(
                    OidcParameterNames.NONCE,
                    request.nonce(),
                    PkceParameterNames.CODE_CHALLENGE,
                    request.codeChallenge(),
                    PkceParameterNames.CODE_CHALLENGE_METHOD,
                    CHALLENGE_METHOD,
                    PROMPT,
                    SELECT_ACCOUNT))
            .build()
            .getAuthorizationRequestUri();

    return URI.create(url);
  }

  @Override
  public ProviderIdentity exchange(final CodeExchange exchange) {
    final Jwt idToken = verify(requestIdToken(exchange));

    final String nonce = idToken.getClaimAsString(IdTokenClaimNames.NONCE);
    if (nonce == null || !sameValue(nonce, exchange.nonce())) {
      log.warn("Google sign-in refused: the ID token nonce does not match");
      throw IdentityErrors.oauthSignInRejected();
    }

    return new ProviderIdentity(
        properties.issuerUri(),
        idToken.getSubject(),
        idToken.getClaimAsString(StandardClaimNames.EMAIL),
        Boolean.TRUE.equals(idToken.getClaimAsBoolean(StandardClaimNames.EMAIL_VERIFIED)),
        idToken.getClaimAsString(StandardClaimNames.NAME));
  }

  private String requestIdToken(final CodeExchange exchange) {
    final OAuth2AuthorizationRequest authorization =
        OAuth2AuthorizationRequest.authorizationCode()
            .authorizationUri(properties.authorizationUri().toString())
            .clientId(properties.clientId())
            .redirectUri(exchange.redirectUri())
            .state(UNUSED_STATE)
            .attributes(Map.of(PkceParameterNames.CODE_VERIFIER, exchange.codeVerifier()))
            .build();
    final OAuth2AuthorizationResponse response =
        OAuth2AuthorizationResponse.success(exchange.code())
            .redirectUri(exchange.redirectUri())
            .state(UNUSED_STATE)
            .build();
    final OAuth2AuthorizationCodeGrantRequest grant =
        new OAuth2AuthorizationCodeGrantRequest(
            registration(exchange.redirectUri()),
            new OAuth2AuthorizationExchange(authorization, response));

    final Object idToken;
    try {
      idToken =
          tokenClient
              .getTokenResponse(grant)
              .getAdditionalParameters()
              .get(OidcParameterNames.ID_TOKEN);
    } catch (final OAuth2AuthorizationException failure) {
      throw exchangeFailure(failure);
    }
    if (!(idToken instanceof String token)) {
      log.warn("Google sign-in refused: the token response has no ID token");
      throw IdentityErrors.oauthSignInRejected();
    }
    return token;
  }

  private RuntimeException exchangeFailure(final OAuth2AuthorizationException failure) {
    final String error = failure.getError().getErrorCode();
    if (!(failure.getCause() instanceof RestClientException) && REFUSED_GRANT.contains(error)) {
      log.info("Google refused the authorization code: {}", error);
      return IdentityErrors.oauthSignInRejected();
    }
    // Includes invalid_client: a wrong id or secret is ours to fix, not the person's.
    log.warn("Google code exchange failed: {}", error);
    return IdentityErrors.oauthProviderUnavailable();
  }

  private Jwt verify(final String idToken) {
    try {
      return decoder().decode(idToken);
    } catch (final BadJwtException refused) {
      log.warn("Google sign-in refused: the ID token is not valid");
      throw IdentityErrors.oauthSignInRejected();
    } catch (final JwtException unreachable) {
      // Anything but a bad token is the key set that could not be read.
      log.warn("Google signing keys are unavailable");
      throw IdentityErrors.oauthProviderUnavailable();
    }
  }

  private JwtDecoder decoder() {
    JwtDecoder decoder = idTokenDecoder;
    if (decoder == null) {
      final NimbusJwtDecoder nimbus =
          NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri().toString())
              .restOperations(new RestTemplate(requestFactory))
              .build();
      nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators()));
      decoder = nimbus;
      idTokenDecoder = decoder;
    }
    return decoder;
  }

  private List<OAuth2TokenValidator<Jwt>> validators() {
    final String clientId = properties.clientId();

    return List.of(
        new JwtTimestampValidator(),
        new JwtClaimValidator<>(JwtClaimNames.EXP, expiry -> expiry != null),
        new JwtClaimValidator<Object>(
            JwtClaimNames.ISS, issuer -> issuer != null && issuers.contains(issuer.toString())),
        new JwtClaimValidator<List<String>>(
            JwtClaimNames.AUD, audience -> audience != null && audience.contains(clientId)),
        new JwtClaimValidator<>(JwtClaimNames.SUB, subject -> subject != null),
        this::issuedToThisClient);
  }

  /** With several audiences the token must say which client it was issued to. */
  private OAuth2TokenValidatorResult issuedToThisClient(final Jwt token) {
    final String party = token.getClaimAsString(AUTHORIZED_PARTY);
    final boolean issuedToUs =
        party == null ? token.getAudience().size() == 1 : party.equals(properties.clientId());

    return issuedToUs
        ? OAuth2TokenValidatorResult.success()
        : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN));
  }

  private ClientRegistration registration(final String redirectUri) {
    return ClientRegistration.withRegistrationId(REGISTRATION_ID)
        .clientId(properties.clientId())
        .clientSecret(properties.clientSecret())
        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri(redirectUri)
        .authorizationUri(properties.authorizationUri().toString())
        .tokenUri(properties.tokenUri().toString())
        .build();
  }

  private static boolean sameValue(final String actual, final String expected) {
    return MessageDigest.isEqual(
        actual.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
  }

  private static ClientHttpRequestFactory requestFactory(final GoogleSignInProperties properties) {
    final JdkClientHttpRequestFactory factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
    factory.setReadTimeout(properties.readTimeout());
    return factory;
  }

  private static RestClientAuthorizationCodeTokenResponseClient tokenClient(
      final ClientHttpRequestFactory requestFactory) {
    final RestClient restClient =
        RestClient.builder()
            .requestFactory(requestFactory)
            .configureMessageConverters(
                converters ->
                    converters
                        .addCustomConverter(new FormHttpMessageConverter())
                        .addCustomConverter(new OAuth2AccessTokenResponseHttpMessageConverter()))
            .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler())
            .build();
    final RestClientAuthorizationCodeTokenResponseClient client =
        new RestClientAuthorizationCodeTokenResponseClient();
    client.setRestClient(restClient);
    return client;
  }
}
