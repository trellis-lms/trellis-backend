package io.trellis.learningcontent.api.dto;

import java.util.Optional;

/**
 * The paid and free calls a worker makes for a video, each under its own daily caps: where captions
 * come from, and {@link #AVAILABILITY}, the check of whether a public video can be shown.
 */
public enum CaptionSource {
  YOUTUBE(null),
  DAMI(CaptionProvider.APIFY),
  SUPADATA(CaptionProvider.SUPADATA),
  STREAMERS(CaptionProvider.APIFY),
  DEAPI(CaptionProvider.APIFY),
  AVAILABILITY(CaptionProvider.APIFY);

  private final CaptionProvider provider;

  CaptionSource(final CaptionProvider provider) {
    this.provider = provider;
  }

  /** False for a call that is only capped here; the caption policy does not list it. */
  public boolean suppliesCaptions() {
    return this != AVAILABILITY;
  }

  /** Empty for a source read without an account. */
  public Optional<CaptionProvider> provider() {
    return Optional.ofNullable(provider);
  }
}
