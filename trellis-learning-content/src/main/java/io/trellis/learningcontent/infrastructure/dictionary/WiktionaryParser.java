package io.trellis.learningcontent.infrastructure.dictionary;

import io.trellis.learningcontent.domain.wordmeaning.policy.DictionaryForms;
import io.trellis.learningcontent.domain.wordmeaning.policy.KanaRomaji;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the two answers of English Wiktionary: the definition endpoint's JSON for the meanings, and
 * the page's HTML for how the word is said, which the JSON leaves out.
 */
final class WiktionaryParser {
  /** One part-of-speech block of the definition answer. */
  record Meanings(String partOfSpeech, List<String> glosses, List<String> lemmas) {}

  /** How one part-of-speech block of a page is said; {@code reading} is Japanese kana. */
  record Sound(String partOfSpeech, String pronunciation, String reading) {}

  /**
   * @param sounds in page order
   * @param meanings those under a Chinese "Definitions" heading, in page order
   * @param pointsTo the page that has the word when this one only refers to it, as a Simplified
   *     Chinese or a kana spelling does; else empty
   */
  record Page(List<Sound> sounds, List<Meanings> meanings, String pointsTo) {
    static final Page NONE = new Page(List.of(), List.of(), "");
  }

  private static final int MAX_BLOCKS = 12;
  private static final int MAX_GLOSSES = 12;
  private static final int MAX_GLOSS = 300;
  private static final int MAX_TEXT = 200;
  private static final Set<String> PARTS_OF_SPEECH =
      Set.of(
          "noun",
          "proper noun",
          "verb",
          "adjective",
          "adverb",
          "pronoun",
          "preposition",
          "postposition",
          "conjunction",
          "interjection",
          "determiner",
          "article",
          "numeral",
          "particle",
          "participle",
          "contraction",
          "phrase",
          "proverb",
          "idiom",
          "counter",
          "classifier",
          "prefix",
          "suffix",
          "adnominal",
          "definitions");
  private static final Map<String, String> LANGUAGE_SECTIONS =
      Map.ofEntries(
          Map.entry("de", "German"),
          Map.entry("en", "English"),
          Map.entry("es", "Spanish"),
          Map.entry("fr", "French"),
          Map.entry("it", "Italian"),
          Map.entry("ja", "Japanese"),
          Map.entry("ko", "Korean"),
          Map.entry("pt", "Portuguese"),
          Map.entry("ru", "Russian"),
          Map.entry("vi", "Vietnamese"),
          Map.entry("zh", "Chinese"));
  private static final Pattern PAGE_TOKENS =
      Pattern.compile(
          "<h[3-6]\\b[^>]*?\\bid=\"(?<heading>[^\"]*)\""
              + "|(?<item><li\\b)"
              + "|<span class=\"IPA[^\"]*\"[^>]*>(?<ipa>[^<]*)</span>"
              + "|<span class=\"zhpron-monospace[^\"]*pinyin-[ts]+-form-of[^>]*>(?<pinyin>.*?)</span>"
              + "|<strong class=\"Jpan headword\"[^>]*>(?<kana>.*?)</strong>"
              + "|<span\\b[^>]*?class=\"headword-tr[^>]*>(?<roman>.*?)</span>",
          Pattern.DOTALL);
  private static final Pattern NEXT_LANGUAGE = Pattern.compile("<h2\\b");
  private static final Pattern JAPANESE_SEE =
      Pattern.compile(
          "class=\"wikitable ja-see.*?【<a\\b[^>]*?\\btitle=\"([^\"]+)\"", Pattern.DOTALL);
  private static final Pattern DEFINITIONS_HEADING =
      Pattern.compile("<h[3-6]\\b[^>]*?\\bid=\"Definitions(?:_\\d+)*\"");
  private static final Pattern NEXT_HEADING = Pattern.compile("<h[2-6]\\b");
  // The tags that decide whether text belongs to a top-level item of a list of meanings.
  private static final Pattern LIST_TAG = Pattern.compile("<(/?)(ol|ul|dl|li)\\b[^>]*>");
  private static final Pattern TRADITIONAL =
      Pattern.compile("see <span class=\"Hant[^\"]*\"[^>]*>(.*?)</span>", Pattern.DOTALL);
  private static final Pattern RUBY =
      Pattern.compile("<ruby[^>]*>.*?<rt[^>]*>(.*?)</rt>.*?</ruby>", Pattern.DOTALL);
  private static final Pattern KANA = Pattern.compile("[\\p{IsHiragana}\\p{IsKatakana}ー]+");
  private static final Pattern FORM_LINK =
      Pattern.compile("form-of-definition-link.*?<a\\b[^>]*?\\btitle=\"([^\"]*)\"", Pattern.DOTALL);
  // Style sheets, and the numbered sub-meanings listed under a meaning.
  private static final Pattern NOT_THE_GLOSS =
      Pattern.compile("<style\\b.*?</style>|<ol\\b.*", Pattern.DOTALL);
  private static final Pattern TAGS = Pattern.compile("<[^>]*>");
  private static final Pattern ENTITY = Pattern.compile("&(#x?[0-9a-fA-F]+|[a-z]+);");
  private static final Pattern SPACES = Pattern.compile("[\\s\\u00a0]+");
  private static final Pattern NOTE = Pattern.compile("[,;(\\[/].*$|⫽");

  private final JsonMapper json = JsonMapper.builder().build();

  List<Meanings> definitions(final String body, final String language) {
    final List<Meanings> blocks = new ArrayList<>();
    // The same key also holds blocks that belong to no language, such as ISO codes.
    final String name = LANGUAGE_SECTIONS.getOrDefault(language, "");
    for (final JsonNode block : json.readTree(body).path(language)) {
      if (!name.equals(block.path("language").asString(""))) {
        continue;
      }
      final List<String> glosses = new ArrayList<>();
      final Set<String> lemmas = new LinkedHashSet<>();
      for (final JsonNode definition : block.path("definitions")) {
        add(definition.path("definition").asString(""), language, glosses, lemmas);
      }
      if ((!glosses.isEmpty() || !lemmas.isEmpty()) && blocks.size() < MAX_BLOCKS) {
        blocks.add(
            new Meanings(
                block.path("partOfSpeech").asString("").toLowerCase(Locale.ROOT),
                List.copyOf(glosses),
                List.copyOf(lemmas)));
      }
    }
    return List.copyOf(blocks);
  }

  Page page(final String html, final String language) {
    final String section = sectionOf(html, LANGUAGE_SECTIONS.getOrDefault(language, ""));
    if (section.isEmpty()) {
      return Page.NONE;
    }
    return new Page(
        soundsOf(section, language),
        "zh".equals(language) ? definitionsOf(section, language) : List.of(),
        pointsTo(section, language));
  }

  private static String pointsTo(final String section, final String language) {
    final Matcher see =
        switch (language) {
          case "zh" -> TRADITIONAL.matcher(section);
          case "ja" -> JAPANESE_SEE.matcher(section);
          default -> null;
        };
    return see != null && see.find() ? textOf(see.group(1)) : "";
  }

  // One block per heading, empty ones too, so that the nth is said like the nth sound.
  private static List<Meanings> definitionsOf(final String section, final String language) {
    final List<Meanings> blocks = new ArrayList<>();
    final Matcher heading = DEFINITIONS_HEADING.matcher(section);
    while (heading.find() && blocks.size() < MAX_BLOCKS) {
      final Matcher next = NEXT_HEADING.matcher(section);
      final int end = next.find(heading.end()) ? next.start() : section.length();
      final List<String> glosses = new ArrayList<>();
      final Set<String> lemmas = new LinkedHashSet<>();
      for (final String item : itemsOf(section.substring(heading.end(), end))) {
        add(item, language, glosses, lemmas);
      }
      blocks.add(new Meanings("definitions", List.copyOf(glosses), List.copyOf(lemmas)));
    }
    return List.copyOf(blocks);
  }

  /** The items of the first ordered list, without the lists of examples and sub-meanings inside. */
  private static List<String> itemsOf(final String html) {
    final List<String> items = new ArrayList<>();
    final StringBuilder item = new StringBuilder();
    final Matcher tag = LIST_TAG.matcher(html);
    int depth = 0;
    int from = 0;
    while (tag.find()) {
      // Depth 1 is the list itself; anything deeper is not the meaning's own text.
      if (depth == 1) {
        item.append(html, from, tag.start());
      }
      from = tag.end();
      final boolean isClosing = !tag.group(1).isEmpty();
      if ("li".equals(tag.group(2))) {
        if (depth == 1 && isClosing) {
          items.add(item.toString());
          item.setLength(0);
        }
      } else if (depth > 0 || "ol".equals(tag.group(2))) {
        depth += isClosing ? -1 : 1;
        if (depth == 0) {
          break;
        }
      }
    }
    return items;
  }

  // A definition that points to another word gives a lemma; any other gives a meaning.
  private static void add(
      final String html,
      final String language,
      final List<String> glosses,
      final Set<String> lemmas) {
    final Matcher form = FORM_LINK.matcher(html);
    if (form.find()) {
      final String lemma = lemmaOf(form.group(1), language);
      if (!lemma.isEmpty()) {
        lemmas.add(lemma);
      }
      return;
    }
    final String gloss = textOf(NOT_THE_GLOSS.matcher(html).replaceAll(""));
    if (!gloss.isEmpty() && glosses.size() < MAX_GLOSSES) {
      glosses.add(gloss.length() <= MAX_GLOSS ? gloss : gloss.substring(0, MAX_GLOSS));
    }
  }

  private static String sectionOf(final String html, final String name) {
    final Matcher start = Pattern.compile("<h2\\b[^>]*\\bid=\"" + name + "\"").matcher(html);
    if (name.isEmpty() || !start.find()) {
      return "";
    }
    final Matcher next = NEXT_LANGUAGE.matcher(html);
    return html.substring(start.end(), next.find(start.end()) ? next.start() : html.length());
  }

  // Pronunciation sits either under its own heading, before the parts of speech it applies to, or
  // (Japanese and Korean) in the line that opens each part of speech.
  private static List<Sound> soundsOf(final String section, final String language) {
    final boolean isHeadword = "ja".equals(language) || "ko".equals(language);
    final boolean isEnglish = "en".equals(language);
    final List<Sound> sounds = new ArrayList<>();
    final Matcher token = PAGE_TOKENS.matcher(section);

    String beforeEtymologies = "";
    String said = "";
    int rank = 0;
    int itemStart = 0;
    boolean inPronunciation = false;
    boolean hasEtymologies = false;
    int headword = -1;
    while (token.find()) {
      final String heading = token.group("heading");
      if (heading != null) {
        final String name =
            heading.replaceAll("_\\d+(_\\d+)?$", "").replace('_', ' ').toLowerCase(Locale.ROOT);
        inPronunciation = "pronunciation".equals(name);
        headword = -1;
        if (inPronunciation) {
          said = "";
          rank = 0;
        } else if ("etymology".equals(name)) {
          hasEtymologies = true;
          said = beforeEtymologies;
          rank = said.isEmpty() ? 0 : Integer.MAX_VALUE;
        } else if (PARTS_OF_SPEECH.contains(name) && sounds.size() < MAX_BLOCKS) {
          headword = sounds.size();
          sounds.add(new Sound(name, isHeadword ? "" : said, ""));
        }
        continue;
      }
      if (token.group("item") != null) {
        itemStart = token.start();
        continue;
      }
      if (isHeadword) {
        if (headword >= 0) {
          sounds.set(headword, withHeadword(sounds.get(headword), token, language));
        }
        continue;
      }
      if (!inPronunciation) {
        continue;
      }
      String found = "";
      int foundRank = 0;
      if ("zh".equals(language) && token.group("pinyin") != null) {
        found = NOTE.matcher(textOf(token.group("pinyin"))).replaceAll("").strip();
        found = found.toLowerCase(Locale.ROOT);
        foundRank = 1;
      } else if (!"zh".equals(language) && token.group("ipa") != null) {
        found = textOf(token.group("ipa"));
        // Rhymes are listed with a leading hyphen; a phonemic transcription goes between slashes.
        if (!found.isEmpty() && found.charAt(0) != '-') {
          final int accent =
              isEnglish ? accentOf(textOf(section.substring(itemStart, token.start()))) : 1;
          foundRank = accent == 0 ? 0 : accent * 2 + (found.startsWith("/") ? 1 : 0);
        }
      }
      if (foundRank > rank && found.length() <= MAX_TEXT) {
        said = found;
        rank = foundRank;
        if (!hasEtymologies && sounds.isEmpty()) {
          beforeEtymologies = found;
        }
      }
    }
    return List.copyOf(sounds);
  }

  private static Sound withHeadword(final Sound sound, final Matcher token, final String language) {
    if ("ja".equals(language) && token.group("kana") != null && sound.reading().isEmpty()) {
      final String kana = textOf(RUBY.matcher(token.group("kana")).replaceAll("$1"));
      if (KANA.matcher(kana).matches()) {
        return new Sound(
            sound.partOfSpeech(),
            sound.pronunciation().isEmpty() ? KanaRomaji.of(kana) : sound.pronunciation(),
            kana);
      }
    }
    if (token.group("roman") != null) {
      final String roman = textOf(token.group("roman")).toLowerCase(Locale.ROOT);
      // The first romanisation of the line is the headword's; a Japanese one replaces the guess
      // from kana.
      final boolean isFirst =
          sound.pronunciation().isEmpty()
              || sound.pronunciation().equals(KanaRomaji.of(sound.reading()));
      if (isFirst && roman.length() <= MAX_TEXT) {
        return new Sound(sound.partOfSpeech(), roman, sound.reading());
      }
    }
    return sound;
  }

  // English lists every accent. American first, then British, then unlabelled; others not at all.
  private static int accentOf(final String line) {
    final int open = line.indexOf('(');
    final int ipa = line.indexOf("IPA");
    final String label = open >= 0 && open < ipa ? line.substring(0, ipa) : "";
    if (label.contains("General American") || label.contains("(US") || label.contains("GenAm")) {
      return label.contains("weak") ? 2 : 4;
    }
    if (label.contains("Received Pronunciation") || label.contains("UK")) {
      return label.contains("weak") ? 1 : 3;
    }
    return label.isEmpty() ? 2 : 0;
  }

  private static String lemmaOf(final String title, final String language) {
    final int anchor = title.indexOf('#');
    final String lemma = decoded(anchor < 0 ? title : title.substring(0, anchor)).strip();
    // A colon marks an appendix or another wiki, not a word.
    if (lemma.length() > MAX_TEXT || lemma.indexOf(':') >= 0) {
      return "";
    }
    return "ru".equals(language) ? DictionaryForms.unstressed(lemma) : lemma;
  }

  private static String textOf(final String html) {
    return SPACES.matcher(decoded(TAGS.matcher(html).replaceAll(""))).replaceAll(" ").strip();
  }

  private static String decoded(final String text) {
    return ENTITY
        .matcher(text)
        .replaceAll(match -> Matcher.quoteReplacement(characterOf(match.group(1), match.group())));
  }

  private static String characterOf(final String name, final String asWritten) {
    return switch (name) {
      case "amp" -> "&";
      case "lt" -> "<";
      case "gt" -> ">";
      case "quot" -> "\"";
      case "nbsp" -> " ";
      default -> {
        if (name.charAt(0) != '#') {
          yield asWritten;
        }
        final boolean isHex = name.length() > 1 && name.charAt(1) == 'x';
        final int code = Integer.parseInt(name.substring(isHex ? 2 : 1), isHex ? 16 : 10);
        yield Character.isValidCodePoint(code) && code != 0 ? Character.toString(code) : "";
      }
    };
  }
}
