package io.trellis.identity.web.rest.dto.guide;

import io.trellis.identity.api.dto.GuideLimits;
import io.trellis.identity.domain.guide.GuideRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** The guides a browser had remembered as closed. */
public record ImportHiddenGuidesRequest(
    @NotNull @Size(min = 1, max = GuideLimits.MAX_IMPORT) List<@NotNull @Valid Item> items) {

  public record Item(
      @NotNull GuideRole role, @NotNull @Pattern(regexp = GuideLimits.KEY_PATTERN) String key) {}
}
