package io.trellis.platform.web.filter;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;

/**
 * What an HTTP request may do under an audience preview: read. Every unsafe method is refused
 * before a controller runs, because a preview must change nothing for real learners.
 *
 * <p>Two paths are exempt. The preview endpoints themselves, so the UI can still end a preview.
 * GraphQL, which is always a POST: its mutations are refused one level down, where the operation
 * type is known.
 */
final class PreviewReadOnlyPolicy {
  static final String PREVIEW_ENDPOINTS = "/api/previews";
  static final String GRAPHQL_ENDPOINT = "/api/graphql";

  private static final String PATH_SEPARATOR = "/";
  private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

  private PreviewReadOnlyPolicy() {}

  static boolean permits(final HttpServletRequest request) {
    if (SAFE_METHODS.contains(request.getMethod())) {
      return true;
    }
    final String path = request.getRequestURI().substring(request.getContextPath().length());
    return isUnder(path, PREVIEW_ENDPOINTS) || path.equals(GRAPHQL_ENDPOINT);
  }

  private static boolean isUnder(final String path, final String root) {
    return path.equals(root) || path.startsWith(root + PATH_SEPARATOR);
  }
}
