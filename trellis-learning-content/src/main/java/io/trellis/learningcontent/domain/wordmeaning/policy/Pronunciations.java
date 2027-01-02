package io.trellis.learningcontent.domain.wordmeaning.policy;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Keeps only a pronunciation written in the notation of its language, so that a provider's
 * respelling ("TIDE"), tone numbers or a script echoed back never reach a learner's card.
 */
public final class Pronunciations {
  /** The transcription and, for Japanese, the kana; either may be empty. */
  public record Spoken(String pronunciation, String reading) {}

  // Latin letters, the IPA blocks, modifiers (stress, length, tone) and combining marks, plus the
  // few IPA letters that live in Latin-1, Latin Extended-A and Greek.
  private static final Pattern IPA_CHARACTERS =
      Pattern.compile("[a-z\\u0250-\\u036F\\u1D00-\\u1DBF æçðøħŋœβθχ.‿|()-]+");
  private static final Pattern PLAIN_LATIN = Pattern.compile("[a-z .-]+");
  // English, French and German words are practically never written in IPA with plain letters only.
  private static final Set<String> NEEDS_IPA_SYMBOL = Set.of("de", "en", "fr");
  private static final Pattern IPA_DELIMITERS = Pattern.compile("^[/\\[]+|[/\\]]+$");
  private static final String TONED = "āáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜńňǹḿ";
  private static final Pattern PINYIN_CHARACTERS = Pattern.compile("[a-zü" + TONED + " '’-]+");
  private static final Pattern TONE_MARK = Pattern.compile("[" + TONED + "]");
  // Particles said without a tone, so their pinyin rightly carries no mark.
  private static final Pattern NEUTRAL_ONLY = Pattern.compile("[的了吗呢吧啊着过么们地得呀啦嘛麼嗎們過著]+");
  private static final Pattern KOREAN_ROMANIZATION = Pattern.compile("[a-z .-]+");
  private static final Pattern ROMAJI = Pattern.compile("[a-zāīūēō '’-]+");
  private static final Pattern KANA = Pattern.compile("[\\p{IsHiragana}\\p{IsKatakana}ー・ ]+");
  private static final Pattern HAN = Pattern.compile("\\p{IsHan}");
  private static final Pattern SPACES = Pattern.compile("\\s+");

  private Pronunciations() {}

  /** Empty when what the provider wrote is not in the language's notation. */
  public static Optional<Spoken> check(
      final String language, final String word, final String pronunciation, final String reading) {
    return check(language, word, pronunciation, reading, true);
  }

  /**
   * As {@link #check}, for a dictionary's transcription: it is not a respelling, so French "/nu/"
   * needs no letter of its own to count as IPA.
   */
  public static Optional<Spoken> checkDictionary(
      final String language, final String word, final String pronunciation, final String reading) {
    return check(language, word, pronunciation, reading, false);
  }

  private static Optional<Spoken> check(
      final String language,
      final String word,
      final String pronunciation,
      final String reading,
      final boolean isRespellingPossible) {
    final String text = Normalizer.normalize(pronunciation, Normalizer.Form.NFC).strip();
    if (text.isEmpty()) {
      return Optional.empty();
    }

    return switch (PronunciationScheme.of(language)) {
      case IPA ->
          ipa(
              isRespellingPossible
                  && NEEDS_IPA_SYMBOL.contains(PronunciationScheme.baseOf(language)),
              text);
      case PINYIN -> pinyin(word, text.toLowerCase(Locale.ROOT));
      case REVISED_ROMANIZATION -> latin(KOREAN_ROMANIZATION, text.toLowerCase(Locale.ROOT));
      case HEPBURN -> japanese(word, text.toLowerCase(Locale.ROOT), reading.strip());
      case ANY -> Optional.of(new Spoken(text, ""));
    };
  }

  /**
   * The readings a saved card carries: one per Chinese character for Chinese (as for saved
   * sentences), kana before romaji for Japanese, else the transcription itself.
   */
  public static List<String> ofCard(
      final String language, final String word, final String pronunciation, final String reading) {
    if (pronunciation.isEmpty()) {
      return List.of();
    }
    final PronunciationScheme scheme = PronunciationScheme.of(language);
    if (scheme == PronunciationScheme.PINYIN) {
      final String[] syllables = SPACES.split(pronunciation);
      final long characters = HAN.matcher(word).results().count();
      return syllables.length == characters ? List.of(syllables) : List.of(pronunciation);
    }
    if (scheme == PronunciationScheme.HEPBURN && !reading.isEmpty() && !reading.equals(word)) {
      return List.of(reading, pronunciation);
    }
    return List.of(pronunciation);
  }

  private static Optional<Spoken> ipa(final boolean needsSymbol, final String text) {
    final String bare = IPA_DELIMITERS.matcher(text).replaceAll("").strip();
    final String decomposed = Normalizer.normalize(bare, Normalizer.Form.NFD);
    if (!IPA_CHARACTERS.matcher(decomposed).matches()
        || needsSymbol && PLAIN_LATIN.matcher(decomposed).matches()) {
      return Optional.empty();
    }
    return Optional.of(new Spoken("/" + bare + "/", ""));
  }

  private static Optional<Spoken> pinyin(final String word, final String text) {
    final boolean toned = TONE_MARK.matcher(text).find() || NEUTRAL_ONLY.matcher(word).matches();
    return toned ? latin(PINYIN_CHARACTERS, text) : Optional.empty();
  }

  private static Optional<Spoken> japanese(
      final String word, final String romaji, final String reading) {
    final boolean isKana = KANA.matcher(reading).matches();
    if (!ROMAJI.matcher(romaji).matches() || !isKana && HAN.matcher(word).find()) {
      return Optional.empty();
    }
    return Optional.of(new Spoken(romaji, isKana ? reading : ""));
  }

  private static Optional<Spoken> latin(final Pattern allowed, final String text) {
    return allowed.matcher(text).matches() ? Optional.of(new Spoken(text, "")) : Optional.empty();
  }
}
