package io.trellis.platform.web.filter;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.unit.DataSize;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Caps the body of an {@code /api} request. Tomcat bounds only form posts, so without this a JSON
 * body of any size is buffered by the message converter. A declared Content-Length over the cap is
 * refused with 413 before any byte is read; a chunked or understated body is counted as it is read
 * and fails the read as soon as it passes the cap.
 */
public final class RequestBodyLimitFilter extends OncePerRequestFilter {
  private static final String API_PREFIX = "/api/";
  private final long maxBytes;
  private final long largeMaxBytes;
  private final List<String> largePaths;
  private final ProblemResponseWriter problems;
  private final AntPathMatcher paths = new AntPathMatcher();

  public RequestBodyLimitFilter(
      final DataSize max,
      final DataSize largeMax,
      final List<String> largePaths,
      final ProblemResponseWriter problems) {
    this.maxBytes = max.toBytes();
    this.largeMaxBytes = largeMax.toBytes();
    this.largePaths = List.copyOf(largePaths);
    this.problems = problems;
  }

  @Override
  protected boolean shouldNotFilter(final HttpServletRequest request) {
    return !request.getRequestURI().startsWith(API_PREFIX);
  }

  @Override
  protected void doFilterInternal(
      final HttpServletRequest request, final HttpServletResponse response, final FilterChain chain)
      throws ServletException, IOException {
    final long limit = limitFor(request.getRequestURI());
    if (request.getContentLengthLong() > limit) {
      problems.write(request, response, tooLarge(limit));
      return;
    }
    chain.doFilter(new LimitedRequest(request, limit), response);
  }

  private long limitFor(final String path) {
    return largePaths.stream().anyMatch(pattern -> paths.match(pattern, path))
        ? largeMaxBytes
        : maxBytes;
  }

  private static TrellisException tooLarge(final long limit) {
    return new TrellisException(
        PlatformErrorCode.PAYLOAD_TOO_LARGE,
        CommonMessages.REQUEST_BODY_TOO_LARGE.formatted(limit));
  }

  private static final class LimitedRequest extends HttpServletRequestWrapper {
    private final long limit;
    private ServletInputStream counting;

    LimitedRequest(final HttpServletRequest request, final long limit) {
      super(request);
      this.limit = limit;
    }

    @Override
    public ServletInputStream getInputStream() throws IOException {
      if (counting == null) {
        counting = new CountingInputStream(super.getInputStream(), limit);
      }
      return counting;
    }

    @Override
    public BufferedReader getReader() throws IOException {
      final String encoding = getCharacterEncoding();
      return new BufferedReader(
          new InputStreamReader(
              getInputStream(),
              encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding)));
    }
  }

  private static final class CountingInputStream extends ServletInputStream {
    private final ServletInputStream delegate;
    private final long limit;
    private long read;

    CountingInputStream(final ServletInputStream delegate, final long limit) {
      this.delegate = delegate;
      this.limit = limit;
    }

    @Override
    public int read() throws IOException {
      final int value = delegate.read();
      if (value >= 0) count(1);
      return value;
    }

    @Override
    public int read(final byte[] buffer, final int offset, final int length) throws IOException {
      final int count = delegate.read(buffer, offset, length);
      if (count > 0) count(count);
      return count;
    }

    private void count(final int bytes) throws RequestBodyTooLargeException {
      read += bytes;
      if (read > limit) throw new RequestBodyTooLargeException(limit);
    }

    @Override
    public boolean isFinished() {
      return delegate.isFinished();
    }

    @Override
    public boolean isReady() {
      return delegate.isReady();
    }

    @Override
    public void setReadListener(final ReadListener listener) {
      delegate.setReadListener(listener);
    }
  }
}
