package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import java.util.List;

/** The whole list in its new order. */
public record SaveCaptionPolicyCommand(long expectedVersion, List<CaptionSourceSetting> settings) {}
