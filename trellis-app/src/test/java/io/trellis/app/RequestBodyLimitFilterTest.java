package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.common.context.TraceContextAccessor;
import io.trellis.platform.web.error.ProblemFactory;
import io.trellis.platform.web.error.ProblemResponseWriter;
import io.trellis.platform.web.error.TrellisProblemMapper;
import io.trellis.platform.web.filter.RequestBodyLimitFilter;
import io.trellis.platform.web.filter.RequestBodyTooLargeException;
import io.trellis.platform.web.path.LoggablePath;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.util.unit.DataSize;
import tools.jackson.databind.json.JsonMapper;

class RequestBodyLimitFilterTest {
  private static final int SMALL = 16;
  private static final int LARGE = 64;
  private final RequestBodyLimitFilter filter =
      new RequestBodyLimitFilter(
          DataSize.ofBytes(SMALL),
          DataSize.ofBytes(LARGE),
          List.of("/api/video-transcripts/**"),
          new ProblemResponseWriter(
              new ProblemFactory(
                  List.of(new TrellisProblemMapper()),
                  TraceContextAccessor.NOOP,
                  new LoggablePath(List::of)),
              JsonMapper.builder().build()));

  @Test
  void declaredLengthOverTheCapIsRefusedWith413BeforeAnyRead() throws Exception {
    // Given
    val request = request("/api/courses", SMALL + 1);
    val response = new MockHttpServletResponse();
    val neverRuns =
        (FilterChain)
            (req, res) -> {
              throw new AssertionError("controller must not run");
            };

    // When
    filter.doFilter(request, response, neverRuns);

    // Then
    assertEquals(413, response.getStatus());
  }

  @Test
  void streamedBodyOverTheCapFailsTheReadEvenWhenLengthIsNotDeclared() throws Exception {
    // Given
    val request = request("/api/courses", SMALL + 1);
    request.setContent(new byte[SMALL + 1]);
    request.addHeader("Transfer-Encoding", "chunked");
    val understated = new LengthHidingRequest(request);

    // When & Then
    filter.doFilter(
        understated,
        new MockHttpServletResponse(),
        (req, res) ->
            assertThrows(
                RequestBodyTooLargeException.class, () -> req.getInputStream().readAllBytes()));
  }

  @Test
  void transcriptResultPathsGetTheLargerCap() throws Exception {
    // Given
    val request = request("/api/video-transcripts/7/result", SMALL + 1);
    val response = new MockHttpServletResponse();

    // When
    filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(200));

    // Then
    assertEquals(200, response.getStatus());
  }

  private static MockHttpServletRequest request(final String path, final int length) {
    val request = new MockHttpServletRequest("PUT", path);
    request.setContent(new byte[length]);
    return request;
  }

  /** Hides the length the way a chunked request does. */
  private static final class LengthHidingRequest
      extends jakarta.servlet.http.HttpServletRequestWrapper {
    LengthHidingRequest(final MockHttpServletRequest request) {
      super(request);
    }

    @Override
    public long getContentLengthLong() {
      return -1;
    }
  }
}
