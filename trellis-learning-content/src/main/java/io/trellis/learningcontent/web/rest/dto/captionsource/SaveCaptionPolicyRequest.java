package io.trellis.learningcontent.web.rest.dto.captionsource;

import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveCaptionPolicyCommand;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * The whole list in its order of use.
 *
 * @param dailyRequestsPerUser new transcripts one person may ask a day; left out, it is unchanged
 */
public record SaveCaptionPolicyRequest(
    @NotNull @Size(max = 20) List<@Valid @NotNull CaptionSourceItem> sources,
    Integer dailyRequestsPerUser) {

  public record CaptionSourceItem(
      @NotNull CaptionSource source,
      @NotNull Boolean enabled,
      Long dailyCostCapMicros,
      Integer dailyCallCap) {}

  public SaveCaptionPolicyCommand toCommand(final long expectedVersion) {
    return new SaveCaptionPolicyCommand(
        expectedVersion,
        sources.stream()
            .map(
                item ->
                    new CaptionSourceSetting(
                        item.source(),
                        item.enabled(),
                        item.dailyCostCapMicros(),
                        item.dailyCallCap()))
            .toList(),
        dailyRequestsPerUser);
  }
}
