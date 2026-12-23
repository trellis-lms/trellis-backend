package io.trellis.learningcontent.web.rest.dto.captionsource;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.usecase.captionsource.ReportCaptionStatusCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record ReportCaptionStatusRequest(
    @Size(max = 20) List<@Valid @NotNull CaptionRestItem> rests,
    @Size(max = 20) List<@Valid @NotNull RejectedKeyItem> rejectedKeys) {

  public record CaptionRestItem(
      @NotNull CaptionSource source, @NotNull Instant until, Long keyRevision) {}

  public record RejectedKeyItem(@NotNull CaptionProvider provider, @NotNull Long revision) {}

  public ReportCaptionStatusCommand toCommand() {
    return new ReportCaptionStatusCommand(
        rests == null
            ? List.of()
            : rests.stream()
                .map(
                    item ->
                        new ReportCaptionStatusCommand.Rest(
                            item.source(), item.until(), item.keyRevision()))
                .toList(),
        rejectedKeys == null
            ? List.of()
            : rejectedKeys.stream()
                .map(
                    item ->
                        new ReportCaptionStatusCommand.RejectedKey(
                            item.provider(), item.revision()))
                .toList());
  }
}
