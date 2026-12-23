package io.trellis.assessment.domain.question.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rearranges entries whose order would give the answer away (ordering items, the right side of
 * matching). The new order comes from a digest of each text, so it says nothing about how the
 * author typed them, and saving the same question twice arranges it the same way. Ids are
 * renumbered too, because a client may number them in the order it was given.
 */
final class NeutralOrder {
  private static final String DIGEST = "SHA-256";
  private static final String ID_PREFIX = "n";

  private NeutralOrder() {}

  /** The rearranged entries, and the new id of each old one. */
  record Arranged(List<ContentEntry> entries, Map<String, String> ids) {}

  static Arranged arrange(final List<ContentEntry> entries) {
    final List<ContentEntry> sorted =
        entries.stream()
            .sorted(Comparator.comparing((ContentEntry entry) -> digest(entry.text())))
            .toList();
    final List<ContentEntry> arranged = new ArrayList<>();
    final Map<String, String> ids = new LinkedHashMap<>();
    for (final ContentEntry entry : sorted) {
      final String id = ID_PREFIX + (arranged.size() + 1);
      ids.put(entry.id(), id);
      arranged.add(new ContentEntry(id, entry.text()));
    }
    return new Arranged(List.copyOf(arranged), ids);
  }

  private static String digest(final String text) {
    try {
      final MessageDigest digest = MessageDigest.getInstance(DIGEST);
      return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException unsupported) {
      // Every Java runtime is required to provide SHA-256.
      throw new IllegalStateException(unsupported);
    }
  }
}
