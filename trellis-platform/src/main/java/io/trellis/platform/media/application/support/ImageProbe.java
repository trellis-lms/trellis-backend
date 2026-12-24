package io.trellis.platform.media.application.support;

import io.trellis.platform.media.application.model.ImageInfo;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/**
 * Tells a picture's real type from its first bytes, and reads its width and height from the header
 * when they are there. The declared type and the file name are never trusted. SVG is text that can
 * carry script, so it is not a picture here.
 */
public final class ImageProbe {
  public static final String PNG = "image/png";
  public static final String JPEG = "image/jpeg";
  public static final String WEBP = "image/webp";
  public static final String GIF = "image/gif";

  /** Enough for any header, including a JPEG whose frame header follows a large EXIF block. */
  public static final int HEADER_BYTES = 64 * 1024;

  private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
  private static final byte[] GIF87 = "GIF87a".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] GIF89 = "GIF89a".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] WEBP_TAG = "WEBP".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] VP8 = "VP8 ".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] VP8L = "VP8L".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] VP8X = "VP8X".getBytes(StandardCharsets.US_ASCII);
  private static final int JPEG_MARKER = 0xFF;
  private static final int JPEG_SOI = 0xD8;
  private static final int JPEG_DHT = 0xC4;
  private static final int JPEG_JPG = 0xC8;
  private static final int JPEG_DAC = 0xCC;
  private static final int JPEG_SOF_FIRST = 0xC0;
  private static final int JPEG_SOF_LAST = 0xCF;
  private static final int JPEG_SOS = 0xDA;

  private ImageProbe() {}

  /** The picture's type and size, or empty when the bytes are not an accepted picture. */
  public static Optional<ImageInfo> probe(final byte[] head) {
    if (startsWith(head, 0, PNG_SIGNATURE)) {
      return Optional.of(png(head));
    }
    if (startsWith(head, 0, GIF87) || startsWith(head, 0, GIF89)) {
      return Optional.of(
          new ImageInfo(GIF, nonZero(uint16le(head, 6)), nonZero(uint16le(head, 8))));
    }
    if (startsWith(head, 0, RIFF) && startsWith(head, 8, WEBP_TAG)) {
      return Optional.of(webp(head));
    }
    if (head.length > 2
        && (head[0] & 0xFF) == JPEG_MARKER
        && (head[1] & 0xFF) == JPEG_SOI
        && (head[2] & 0xFF) == JPEG_MARKER) {
      return Optional.of(jpeg(head));
    }
    return Optional.empty();
  }

  private static ImageInfo png(final byte[] head) {
    return new ImageInfo(PNG, nonZero(uint32be(head, 16)), nonZero(uint32be(head, 20)));
  }

  private static ImageInfo webp(final byte[] head) {
    if (startsWith(head, 12, VP8) && head.length >= 30) {
      return new ImageInfo(
          WEBP, nonZero(uint16le(head, 26) & 0x3FFF), nonZero(uint16le(head, 28) & 0x3FFF));
    }
    if (startsWith(head, 12, VP8L) && head.length >= 25) {
      final int b0 = head[21] & 0xFF;
      final int b1 = head[22] & 0xFF;
      final int b2 = head[23] & 0xFF;
      final int b3 = head[24] & 0xFF;
      return new ImageInfo(
          WEBP, 1 + (b0 | (b1 & 0x3F) << 8), 1 + ((b1 >> 6) | b2 << 2 | (b3 & 0x0F) << 10));
    }
    if (startsWith(head, 12, VP8X) && head.length >= 30) {
      return new ImageInfo(WEBP, 1 + uint24le(head, 24), 1 + uint24le(head, 27));
    }
    return new ImageInfo(WEBP, null, null);
  }

  private static ImageInfo jpeg(final byte[] head) {
    int at = 2;
    while (at + 9 < head.length) {
      if ((head[at] & 0xFF) != JPEG_MARKER) {
        break;
      }
      final int marker = head[at + 1] & 0xFF;
      if (marker == JPEG_MARKER) {
        at++;
        continue;
      }
      if (marker == JPEG_SOS) {
        break;
      }
      final int length = uint16be(head, at + 2);
      if (isFrameHeader(marker)) {
        return new ImageInfo(
            JPEG, nonZero(uint16be(head, at + 7)), nonZero(uint16be(head, at + 5)));
      }
      at += 2 + length;
    }
    return new ImageInfo(JPEG, null, null);
  }

  private static boolean isFrameHeader(final int marker) {
    return marker >= JPEG_SOF_FIRST
        && marker <= JPEG_SOF_LAST
        && marker != JPEG_DHT
        && marker != JPEG_JPG
        && marker != JPEG_DAC;
  }

  private static boolean startsWith(final byte[] bytes, final int offset, final byte[] prefix) {
    return bytes.length >= offset + prefix.length
        && Arrays.equals(bytes, offset, offset + prefix.length, prefix, 0, prefix.length);
  }

  private static int uint16le(final byte[] bytes, final int at) {
    return bytes.length < at + 2 ? 0 : (bytes[at] & 0xFF) | (bytes[at + 1] & 0xFF) << 8;
  }

  private static int uint16be(final byte[] bytes, final int at) {
    return bytes.length < at + 2 ? 0 : (bytes[at] & 0xFF) << 8 | (bytes[at + 1] & 0xFF);
  }

  private static int uint24le(final byte[] bytes, final int at) {
    return (bytes[at] & 0xFF) | (bytes[at + 1] & 0xFF) << 8 | (bytes[at + 2] & 0xFF) << 16;
  }

  private static int uint32be(final byte[] bytes, final int at) {
    if (bytes.length < at + 4) {
      return 0;
    }
    final long value =
        (long) (bytes[at] & 0xFF) << 24
            | (bytes[at + 1] & 0xFF) << 16
            | (bytes[at + 2] & 0xFF) << 8
            | (bytes[at + 3] & 0xFF);
    return value > Integer.MAX_VALUE ? 0 : (int) value;
  }

  private static Integer nonZero(final int value) {
    return value > 0 ? value : null;
  }
}
