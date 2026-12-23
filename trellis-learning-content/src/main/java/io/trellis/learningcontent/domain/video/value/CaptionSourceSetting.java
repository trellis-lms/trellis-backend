package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.CaptionSource;

/**
 * One line of the policy; the position in the list is the order of use.
 *
 * @param dailyCostCapMicros spending allowed per UTC day in millionths of a dollar, null for none
 * @param dailyCallCap calls allowed per UTC day, null for no limit
 */
public record CaptionSourceSetting(
    CaptionSource source, boolean enabled, Long dailyCostCapMicros, Integer dailyCallCap) {}
