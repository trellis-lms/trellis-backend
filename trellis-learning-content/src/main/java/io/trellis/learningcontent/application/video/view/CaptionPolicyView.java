package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * What the worker follows; it carries no names and nothing about keys.
 *
 * @param changedAt when the policy or a key last changed. The worker sends it back with a failure,
 *     so a failure found under an older policy is asked again.
 */
public record CaptionPolicyView(
    @NotNull long version, @NotNull List<CaptionSourceView> sources, @NotNull Instant changedAt) {}
