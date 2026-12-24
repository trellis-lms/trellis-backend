package io.trellis.learningcontent.application.video.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The engine version readings should have now; rows of an older one are computed again. */
@Component
public class ReadingEngineVersion {
  @Value("${trellis.video.readings.engine-version:1}")
  private int current;

  public int current() {
    return current;
  }
}
