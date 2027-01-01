package io.trellis.learningcontent.api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Where an administrator lets machine translations be made. Decided by what a browser can do, never
 * by its device.
 *
 * @param shareBrowserTranslations whether a browser's translation is stored for the next learner
 */
public record TranslationRouting(
    @NotNull OnDeviceRoute onDevice,
    @NotNull OtherBrowserRoute otherBrowsers,
    @NotNull boolean shareBrowserTranslations) {

  /** Whether any browser may ask the server; the server cannot tell which kind is asking. */
  public boolean allowsServer() {
    return onDevice != OnDeviceRoute.ON_DEVICE_ONLY || otherBrowsers == OtherBrowserRoute.SERVER;
  }
}
