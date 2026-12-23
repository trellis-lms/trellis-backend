package io.trellis.platform.web.filter;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;

/**
 * What an HTTP request may do under an audience preview: read. Every unsafe method is refused
 * before a controller runs, because a preview must change nothing for real learners.
 *
 * <p>Only the preview endpoints themselves are exempt, so the UI can still end a preview.
 */
final class PreviewReadOnlyPolicy {
  static final String PREVIEW_ENDPOINTS = "/api/previews";

  private static final String PATH_SEPARATOR = "/";
  private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

  private PreviewReadOnlyPolicy() {}

  static boolean permits(final HttpServletRequest request) {
    if (SAFE_METHODS.contains(request.getMethod())) {
      return true;
    }
    final String path = request.getRequestURI().substring(request.getContextPath().length());
    return isUnder(path, PREVIEW_ENDPOINTS);
  }

  private static boolean isUnder(final String path, final String root) {
    return path.equals(root) || path.startsWith(root + PATH_SEPARATOR);
  }
}
