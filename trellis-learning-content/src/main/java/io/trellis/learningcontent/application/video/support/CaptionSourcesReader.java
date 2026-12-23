package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The admin's screen as it stands now. */
@Component
@RequiredArgsConstructor
public class CaptionSourcesReader {
  private final CaptionSourceRepository repository;

  public CaptionSourcesView current() {
    return new CaptionSourcesView(repository.version(), repository.sources());
  }
}
