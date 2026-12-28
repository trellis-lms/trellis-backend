package io.trellis.identity.web.rest.dto.oauth;

/** Shapes of the OAuth and PKCE values a client sends (RFC 6749, RFC 7636). */
final class OAuthFields {
  static final int REDIRECT_URI_MAX = 2048;
  static final int CODE_MAX = 2048;
  static final int LINK_TOKEN_MAX = 128;
  static final int PASSWORD_MAX = 128;

  /** State and nonce: unguessable, URL-safe. */
  static final String RANDOM_VALUE = "[A-Za-z0-9._~-]{16,512}";

  /** A base64url SHA-256 digest. */
  static final String CODE_CHALLENGE = "[A-Za-z0-9_-]{43}";

  static final String CODE_VERIFIER = "[A-Za-z0-9._~-]{43,128}";

  /** Printable ASCII without spaces. */
  static final String CODE = "[\\x21-\\x7E]+";

  static final String LINK_TOKEN = "[A-Za-z0-9_-]+";

  private OAuthFields() {}
}
