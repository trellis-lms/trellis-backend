package io.trellis.platform.media.application.support;

import java.util.Set;

/** The kinds of picture the platform stores. */
public final class MediaTypes {
  /** Object keys start here, then the owner's id, then a random name: never the file name. */
  public static final String KEY_PREFIX = "media/";

  public static final Set<String> ACCEPTED =
      Set.of(ImageProbe.PNG, ImageProbe.JPEG, ImageProbe.WEBP, ImageProbe.GIF);

  private MediaTypes() {}
}
