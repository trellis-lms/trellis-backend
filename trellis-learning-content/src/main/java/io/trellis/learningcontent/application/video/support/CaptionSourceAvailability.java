package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.api.dto.CaptionSource;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The sources the deployed worker has an adapter for; only those can be turned on. */
@Component
public class CaptionSourceAvailability {
  @Value("${trellis.video.caption-sources.available:youtube,supadata,dami,availability}")
  private Set<CaptionSource> available;

  public boolean isAvailable(final CaptionSource source) {
    return available.contains(source);
  }
}
