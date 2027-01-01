package io.trellis.learningcontent.domain.wordmeaning.policy;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The spellings to look a tapped word up by. Over-guessing is harmless: a guess the dictionary does
 * not have is simply not found.
 */
public final class DictionaryForms {
  private static final Pattern ELISION =
      Pattern.compile("^(?:l|d|j|n|s|c|m|t|qu|un|dell|nell|all|sull|dall)'(.+)$");
  private static final Pattern STRESS = Pattern.compile("[\\u0300\\u0301]");
  private static final List<String> KOREAN_ENDINGS =
      List.of(
          "이에요", "예요", "입니다", "에서는", "에서", "으로는", "으로", "부터", "까지", "한테", "에게", "하고", "처럼", "보다",
          "에는", "에도", "이나", "라고", "이랑", "랑", "은", "는", "이", "가", "을", "를", "에", "의", "도", "로", "와",
          "과", "만", "요", "들", "러");
  // Whole words whose dictionary form no ending rule finds, or finds wrongly.
  private static final Map<String, String> JAPANESE_IRREGULAR =
      Map.ofEntries(
          Map.entry("します", "する"),
          Map.entry("しました", "する"),
          Map.entry("しません", "する"),
          Map.entry("しませんでした", "する"),
          Map.entry("しましょう", "する"),
          Map.entry("したい", "する"),
          Map.entry("して", "する"),
          Map.entry("した", "する"),
          Map.entry("しない", "する"),
          Map.entry("きます", "くる"),
          Map.entry("きました", "くる"),
          Map.entry("きません", "くる"),
          Map.entry("こない", "くる"),
          Map.entry("行って", "行く"),
          Map.entry("行った", "行く"),
          Map.entry("いって", "いく"),
          Map.entry("いった", "いく"));
  // The endings that follow a verb's polite or wishing stem.
  private static final List<String> JAPANESE_STEM_ENDINGS =
      List.of("ませんでした", "ましょう", "ました", "ません", "ます", "たい");
  // The last sound of a godan verb's stem, and of its dictionary form.
  private static final Map<Character, Character> GODAN =
      Map.of(
          'き', 'く', 'ぎ', 'ぐ', 'し', 'す', 'ち', 'つ', 'に', 'ぬ', 'び', 'ぶ', 'み', 'む', 'り', 'る', 'い', 'う');
  // Other verb and adjective endings, and what the dictionary form ends in instead.
  private static final String[][] JAPANESE_ENDINGS = {
    {"なかった", "る"},
    {"ない", "る"},
    {"られる", "る"},
    {"よう", "る"},
    {"て", "る"},
    {"た", "る"},
    {"き", "く"},
    {"ぎ", "ぐ"},
    {"し", "す"},
    {"ち", "つ"},
    {"に", "ぬ"},
    {"び", "ぶ"},
    {"み", "む"},
    {"り", "る"},
    {"い", "う"},
    {"か", "く"},
    {"が", "ぐ"},
    {"さ", "す"},
    {"た", "つ"},
    {"ば", "ぶ"},
    {"ま", "む"},
    {"ら", "る"},
    {"わ", "う"},
    {"いて", "く"},
    {"いた", "く"},
    {"いで", "ぐ"},
    {"いだ", "ぐ"},
    {"して", "す"},
    {"した", "す"},
    {"して", "する"},
    {"した", "する"},
    {"って", "う"},
    {"った", "う"},
    {"って", "つ"},
    {"った", "つ"},
    {"って", "る"},
    {"った", "る"},
    {"って", "く"},
    {"った", "く"},
    {"んで", "む"},
    {"んだ", "む"},
    {"んで", "ぶ"},
    {"んだ", "ぶ"},
    {"んで", "ぬ"},
    {"んだ", "ぬ"},
    {"くて", "い"},
    {"くない", "い"},
    {"かった", "い"},
    {"く", "い"}
  };

  private DictionaryForms() {}

  /** The word itself in the ways a dictionary may write it, most literal first. */
  public static List<String> spellings(final String language, final String word) {
    final String base = PronunciationScheme.baseOf(language);
    final String text = Normalizer.normalize(word.strip(), Normalizer.Form.NFC).replace('’', '\'');
    final String lower = text.toLowerCase(Locale.ROOT);

    final Set<String> spellings = new LinkedHashSet<>();
    spellings.add(text);
    spellings.add(lower);
    switch (base) {
      case "de" -> spellings.add(capitalised(lower));
      case "ru" -> spellings.add(unstressed(lower));
      case "en" -> {
        if (lower.endsWith("'s")) {
          spellings.add(lower.substring(0, lower.length() - 2));
        }
      }
      case "fr", "it" -> {
        final Matcher elided = ELISION.matcher(lower);
        if (elided.matches()) {
          spellings.add(elided.group(1));
        }
      }
      default -> {}
    }
    return List.copyOf(spellings);
  }

  /** Dictionary forms guessed by rule, for the languages whose endings hide them. */
  public static List<String> guesses(final String language, final String word) {
    final Set<String> guesses = new LinkedHashSet<>();
    switch (PronunciationScheme.baseOf(language)) {
      case "ko" -> {
        for (final String stem : withoutKoreanEnding(word)) {
          guesses.add(stem);
          guesses.addAll(withoutKoreanEnding(stem));
        }
      }
      case "ja" -> guesses.addAll(japanese(word));
      default -> {}
    }
    guesses.remove(word);
    return List.copyOf(guesses);
  }

  /** Russian dictionaries mark stress in forms; captions do not write it. */
  public static String unstressed(final String text) {
    return Normalizer.normalize(
        STRESS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll(""),
        Normalizer.Form.NFC);
  }

  // Likeliest first: only the first few are looked up.
  private static List<String> japanese(final String word) {
    final String irregular = JAPANESE_IRREGULAR.get(word);
    if (irregular != null) {
      return List.of(irregular);
    }
    final List<String> guesses = new ArrayList<>();
    for (final String ending : JAPANESE_STEM_ENDINGS) {
      if (word.length() > ending.length() && word.endsWith(ending)) {
        final String stem = word.substring(0, word.length() - ending.length());
        final char last = stem.charAt(stem.length() - 1);
        final String before = stem.substring(0, stem.length() - 1);
        // An ichidan verb first, then a godan one, then a noun with "する".
        guesses.add(stem + "る");
        if (GODAN.containsKey(last)) {
          guesses.add(before + GODAN.get(last));
        }
        if (last == 'し') {
          guesses.add(before + "する");
        }
        return guesses;
      }
    }
    for (final String[] rule : JAPANESE_ENDINGS) {
      if (word.endsWith(rule[0])) {
        guesses.add(word.substring(0, word.length() - rule[0].length()) + rule[1]);
      }
    }
    // A bare ichidan stem, such as "食べ".
    guesses.add(word + "る");
    return guesses;
  }

  private static List<String> withoutKoreanEnding(final String word) {
    return KOREAN_ENDINGS.stream()
        .filter(ending -> word.length() > ending.length() && word.endsWith(ending))
        .map(ending -> word.substring(0, word.length() - ending.length()))
        .toList();
  }

  private static String capitalised(final String word) {
    return word.isEmpty() ? word : Character.toTitleCase(word.charAt(0)) + word.substring(1);
  }
}
