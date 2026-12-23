package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.CaptionChangeKind;
import io.trellis.learningcontent.api.dto.CaptionSource;

public record CaptionPolicyChange(CaptionChangeKind kind, CaptionSource source) {}
