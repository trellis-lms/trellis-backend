package io.trellis.learningcontent.api.dto;

import java.util.Optional;

/** Where the worker can get captions from. */
public enum CaptionSource {
  YOUTUBE(null),
  DAMI(CaptionProvider.APIFY),
  SUPADATA(CaptionProvider.SUPADATA),
  STREAMERS(CaptionProvider.APIFY),
  DEAPI(CaptionProvider.APIFY);

  private final CaptionProvider provider;

  CaptionSource(final CaptionProvider provider) {
    this.provider = provider;
  }

  /** Empty for a source read without an account. */
  public Optional<CaptionProvider> provider() {
    return Optional.ofNullable(provider);
  }
}
