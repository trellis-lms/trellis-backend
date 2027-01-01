package io.trellis.learningcontent.domain.wordmeaning.policy;

import java.util.HashMap;
import java.util.Map;

/** Hepburn romanisation of a kana reading. */
public final class KanaRomaji {
  private static final Map<String, String> SYLLABLES = new HashMap<>();
  private static final int KATAKANA_OFFSET = 0x60;

  static {
    final String[] table =
        ("あ a い i う u え e お o か ka き ki く ku け ke こ ko さ sa し shi す su せ se そ so た ta ち chi つ tsu"
                + " て te と to な na に ni ぬ nu ね ne の no は ha ひ hi ふ fu へ he ほ ho ま ma み mi む mu め me"
                + " も mo や ya ゆ yu よ yo ら ra り ri る ru れ re ろ ro わ wa ゐ i ゑ e を o ん n が ga ぎ gi ぐ gu"
                + " げ ge ご go ざ za じ ji ず zu ぜ ze ぞ zo だ da ぢ ji づ zu で de ど do ば ba び bi ぶ bu べ be"
                + " ぼ bo ぱ pa ぴ pi ぷ pu ぺ pe ぽ po ゔ vu ぁ a ぃ i ぅ u ぇ e ぉ o"
                + " きゃ kya きゅ kyu きょ kyo しゃ sha しゅ shu しぇ she しょ sho ちゃ cha ちゅ chu ちぇ che ちょ cho"
                + " にゃ nya にゅ nyu にょ nyo ひゃ hya ひゅ hyu ひょ hyo みゃ mya みゅ myu みょ myo りゃ rya りゅ ryu"
                + " りょ ryo ぎゃ gya ぎゅ gyu ぎょ gyo じゃ ja じゅ ju じぇ je じょ jo びゃ bya びゅ byu びょ byo"
                + " ぴゃ pya ぴゅ pyu ぴょ pyo ふぁ fa ふぃ fi ふぇ fe ふぉ fo てぃ ti でぃ di うぃ wi うぇ we うぉ wo")
            .split(" ");
    for (int i = 0; i < table.length; i += 2) {
      SYLLABLES.put(table[i], table[i + 1]);
    }
  }

  private KanaRomaji() {}

  /** Empty when the text is not all kana. */
  public static String of(final String kana) {
    final StringBuilder hiragana = new StringBuilder();
    for (final char letter : kana.toCharArray()) {
      hiragana.append(letter >= 'ァ' && letter <= 'ヴ' ? (char) (letter - KATAKANA_OFFSET) : letter);
    }

    final StringBuilder romaji = new StringBuilder();
    boolean doubled = false;
    for (int i = 0; i < hiragana.length(); ) {
      final char letter = hiragana.charAt(i);
      if (letter == 'っ') {
        doubled = true;
        i++;
        continue;
      }
      if (letter == 'ー') {
        if (romaji.length() > 0) {
          romaji.append(romaji.charAt(romaji.length() - 1));
        }
        i++;
        continue;
      }
      final boolean pair =
          i + 1 < hiragana.length() && SYLLABLES.containsKey(hiragana.substring(i, i + 2));
      final int length = pair ? 2 : 1;
      final String syllable = SYLLABLES.get(hiragana.substring(i, i + length));
      if (syllable == null) {
        return "";
      }
      if (doubled) {
        romaji.append(syllable.startsWith("ch") ? 't' : syllable.charAt(0));
        doubled = false;
      }
      romaji.append(syllable);
      i += length;
    }
    return romaji.toString();
  }
}
