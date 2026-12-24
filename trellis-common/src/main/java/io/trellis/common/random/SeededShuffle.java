package io.trellis.common.random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A shuffle that the same seed always repeats: FNV-1a turns the seed into 32 bits, mulberry32 walks
 * them and Fisher-Yates deals the items. The web runs the same steps, and {@code
 * contracts/testdata/attempt-order.json} holds the two to each other, so no step may change.
 */
public final class SeededShuffle {
  private static final int FNV_OFFSET = 0x811c9dc5;
  private static final int FNV_PRIME = 0x01000193;
  private static final int STEP = 0x6d2b79f5;
  private static final int MIX_A = 15;
  private static final int MIX_B = 7;
  private static final int MIX_C = 61;
  private static final int MIX_D = 14;
  private static final double RANGE = 0x1p32;

  private SeededShuffle() {}

  public static <T> List<T> shuffled(final String seed, final List<T> items) {
    final List<T> dealt = new ArrayList<>(items);
    int state = hashOf(seed);
    for (int i = dealt.size() - 1; i > 0; i--) {
      state += STEP;
      final int j = (int) Math.floor(fractionOf(state) * (i + 1));
      Collections.swap(dealt, i, j);
    }
    return dealt;
  }

  private static int hashOf(final String seed) {
    int hash = FNV_OFFSET;
    for (int i = 0; i < seed.length(); i++) {
      hash = (hash ^ seed.charAt(i)) * FNV_PRIME;
    }
    return hash;
  }

  private static double fractionOf(final int state) {
    int mixed = (state ^ (state >>> MIX_A)) * (state | 1);
    mixed ^= mixed + (mixed ^ (mixed >>> MIX_B)) * (mixed | MIX_C);
    return Integer.toUnsignedLong(mixed ^ (mixed >>> MIX_D)) / RANGE;
  }
}
