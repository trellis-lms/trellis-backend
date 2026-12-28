package io.trellis.identity.infrastructure.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.web.client.ResponseErrorHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the OAuth error code of any 4xx from a token endpoint. Spring's {@code
 * OAuth2ErrorResponseErrorHandler} reads it on 400 only, which hides a 401 {@code invalid_client}.
 * Nothing but a code of the registered shape leaves this class: the rest of the body is provider
 * text that may echo the code or a secret.
 */
final class TokenEndpointErrorHandler implements ResponseErrorHandler {
  private static final String UNREADABLE = "unreadable_error_response";
  private static final int MAX_BODY_BYTES = 4096;

  /** Registered OAuth error codes are lower-case words joined by underscores (RFC 6749 11.4). */
  private static final Pattern ERROR_CODE = Pattern.compile("[a-z_]{1,64}");

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Override
  public boolean hasError(final ClientHttpResponse response) throws IOException {
    return response.getStatusCode().isError();
  }

  @Override
  public void handleError(final URI url, final HttpMethod method, final ClientHttpResponse response)
      throws IOException {
    final HttpStatusCode status = response.getStatusCode();
    final Optional<String> code =
        status.is4xxClientError() ? errorCode(response.getBody()) : Optional.empty();

    // RFC 6749 5.2 refuses a grant with 400; 401 is for client authentication only.
    throw new TokenEndpointFailure(
        new OAuth2Error(code.orElse(UNREADABLE)), status.isSameCodeAs(HttpStatus.BAD_REQUEST));
  }

  private static Optional<String> errorCode(final InputStream body) throws IOException {
    final byte[] bytes = body.readNBytes(MAX_BODY_BYTES + 1);
    if (bytes.length > MAX_BODY_BYTES) {
      return Optional.empty();
    }
    try {
      final JsonNode error = JSON.readTree(bytes).path(OAuth2ParameterNames.ERROR);
      return error.isString() && ERROR_CODE.matcher(error.stringValue()).matches()
          ? Optional.of(error.stringValue())
          : Optional.empty();
    } catch (final JacksonException malformed) {
      return Optional.empty();
    }
  }
}
