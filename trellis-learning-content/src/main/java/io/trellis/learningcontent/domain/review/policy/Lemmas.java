package io.trellis.learningcontent.domain.review.policy;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The base form of a saved word, so "passions" joins the card of "passion". Release 1 knows English
 * plurals only, the web mock's rule plus the common irregular ones; verb forms stay separate cards,
 * and other languages keep the word as written (lower case, single spaces).
 */
public final class Lemmas {
  private static final String ENGLISH = "en";
  private static final String SUBTAG_SEPARATOR = "-";
  private static final int MIN_STEMMED_LENGTH = 3;
  private static final Pattern SPACES = Pattern.compile("\\s+");
  private static final String SPACE = " ";
  private static final Pattern IES = Pattern.compile("[^aeiou]ies$");
  private static final Pattern ES = Pattern.compile("(ss|x|z|ch|sh)es$");
  private static final Pattern S = Pattern.compile("[^su]s$");
  private static final Map<String, String> IRREGULAR_PLURALS =
      Map.ofEntries(
          Map.entry("children", "child"),
          Map.entry("men", "man"),
          Map.entry("women", "woman"),
          Map.entry("people", "person"),
          Map.entry("feet", "foot"),
          Map.entry("teeth", "tooth"),
          Map.entry("geese", "goose"),
          Map.entry("mice", "mouse"),
          Map.entry("lice", "louse"),
          Map.entry("oxen", "ox"),
          Map.entry("knives", "knife"),
          Map.entry("wives", "wife"),
          Map.entry("lives", "life"),
          Map.entry("leaves", "leaf"),
          Map.entry("halves", "half"),
          Map.entry("wolves", "wolf"),
          Map.entry("shelves", "shelf"),
          Map.entry("thieves", "thief"),
          Map.entry("loaves", "loaf"),
          Map.entry("calves", "calf"),
          Map.entry("elves", "elf"),
          Map.entry("selves", "self"),
          Map.entry("potatoes", "potato"),
          Map.entry("tomatoes", "tomato"),
          Map.entry("heroes", "hero"),
          Map.entry("echoes", "echo"),
          Map.entry("analyses", "analysis"),
          Map.entry("crises", "crisis"),
          Map.entry("theses", "thesis"),
          Map.entry("phenomena", "phenomenon"),
          Map.entry("criteria", "criterion"));

  private Lemmas() {}

  public static String of(final String surface, final String language) {
    final String normalized = Normalizer.normalize(surface, Normalizer.Form.NFC).trim();
    final List<String> words =
        new ArrayList<>(Arrays.asList(SPACES.split(normalized.toLowerCase(Locale.ROOT))));
    final String last = words.removeLast();
    if (!isEnglish(language)) {
      words.add(last);
      return String.join(SPACE, words);
    }

    words.add(singular(last));
    return String.join(SPACE, words);
  }

  private static String singular(final String word) {
    final String irregular = IRREGULAR_PLURALS.get(word);
    if (irregular != null) {
      return irregular;
    }
    if (word.length() <= MIN_STEMMED_LENGTH) {
      return word;
    }
    if (IES.matcher(word).find()) {
      return word.substring(0, word.length() - 3) + "y";
    }
    if (ES.matcher(word).find()) {
      return word.substring(0, word.length() - 2);
    }
    if (S.matcher(word).find()) {
      return word.substring(0, word.length() - 1);
    }
    return word;
  }

  private static boolean isEnglish(final String language) {
    final String primary = language.split(SUBTAG_SEPARATOR, 2)[0];
    return ENGLISH.equalsIgnoreCase(primary);
  }
}
