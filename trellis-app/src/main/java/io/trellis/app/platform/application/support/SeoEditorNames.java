package io.trellis.app.platform.application.support;

import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SeoEditorNames {
  private final UserDisplayNames displayNames;

  /** Null for the seed, a system actor or an account that no longer exists. */
  public String nameOf(final Long userId) {
    return userId == null ? null : displayNames.namesOf(List.of(userId)).get(userId);
  }
}
