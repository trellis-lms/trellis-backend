package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** What the worker follows; it carries no names and nothing about keys. */
public record CaptionPolicyView(@NotNull long version, @NotNull List<CaptionSourceView> sources) {}
