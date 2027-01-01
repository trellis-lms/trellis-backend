package io.trellis.app.support;

import io.trellis.common.http.HttpHeaderNames;
import java.net.http.HttpResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;

/** HTTP driver of the administrator's user directory: transport only, assertions stay in tests. */
@RequiredArgsConstructor
public class UserAdminApi {
  private static final String USERS = "/api/admin/users";
  private final TestApiClient http;

  public HttpResponse<String> list(final int port, final String bearer, final String query)
      throws Exception {
    return http.request(port, HttpMethod.GET.name(), USERS + query, bearer, null);
  }

  public HttpResponse<String> detail(final int port, final String bearer, final Long userId)
      throws Exception {
    return http.request(port, HttpMethod.GET.name(), USERS + "/" + userId, bearer, null);
  }

  public HttpResponse<String> sessions(
      final int port, final String bearer, final Long userId, final String query) throws Exception {
    return http.request(
        port, HttpMethod.GET.name(), USERS + "/" + userId + "/sessions" + query, bearer, null);
  }

  public HttpResponse<String> suspend(
      final int port, final String bearer, final Long userId, final String key, final Object body)
      throws Exception {
    return post(port, bearer, USERS + "/" + userId + "/suspend", key, body);
  }

  public HttpResponse<String> restore(
      final int port, final String bearer, final Long userId, final String key, final Object body)
      throws Exception {
    return post(port, bearer, USERS + "/" + userId + "/restore", key, body);
  }

  public HttpResponse<String> setPassword(
      final int port,
      final String bearer,
      final Long userId,
      final String key,
      final String newPassword,
      final String reason)
      throws Exception {
    return post(
        port,
        bearer,
        USERS + "/" + userId + "/password",
        key,
        Map.of("newPassword", newPassword, "reason", reason));
  }

  public HttpResponse<String> revokeSession(
      final int port,
      final String bearer,
      final Long userId,
      final String sessionId,
      final String key,
      final Object body)
      throws Exception {
    return post(
        port, bearer, USERS + "/" + userId + "/sessions/" + sessionId + "/revoke", key, body);
  }

  public HttpResponse<String> revokeSessions(
      final int port, final String bearer, final Long userId, final String key, final Object body)
      throws Exception {
    return post(port, bearer, USERS + "/" + userId + "/sessions/revoke", key, body);
  }

  public HttpResponse<String> update(
      final int port, final String bearer, final Long userId, final Object body) throws Exception {
    return http.request(port, HttpMethod.PATCH.name(), USERS + "/" + userId, bearer, body);
  }

  public HttpResponse<String> delete(final int port, final String bearer, final Long userId)
      throws Exception {
    return http.request(port, HttpMethod.DELETE.name(), USERS + "/" + userId, bearer, null);
  }

  /** The body every action takes: the reason is the only field. */
  public static Map<String, String> reason(final String text) {
    return Map.of("reason", text);
  }

  private HttpResponse<String> post(
      final int port, final String bearer, final String path, final String key, final Object body)
      throws Exception {
    return http.request(
        port,
        HttpMethod.POST.name(),
        path,
        bearer,
        body,
        Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, key));
  }
}
