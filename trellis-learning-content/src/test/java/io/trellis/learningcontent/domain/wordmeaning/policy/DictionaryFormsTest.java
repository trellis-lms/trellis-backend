package io.trellis.learningcontent.domain.wordmeaning.policy;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DictionaryFormsTest {
  // Only the first three guesses are looked up.
  @ParameterizedTest
  @CsvSource({
    "行きます, 行く",
    "行きました, 行く",
    "行きたい, 行く",
    "行って, 行く",
    "話します, 話す",
    "読みません, 読む",
    "帰りましょう, 帰る",
    "買いませんでした, 買う",
    "食べます, 食べる",
    "食べたい, 食べる",
    "食べて, 食べる",
    "起きます, 起きる",
    "勉強します, 勉強する",
    "勉強して, 勉強する",
    "します, する",
    "したい, する",
    "来ます, 来る",
    "きました, くる",
    "飲んで, 飲む",
    "書いた, 書く"
  })
  void findsTheDictionaryFormOfAJapaneseVerbAmongTheFirstGuesses(
      final String word, final String dictionaryForm) {
    assertTrue(
        DictionaryForms.guesses("ja", word).stream().limit(3).anyMatch(dictionaryForm::equals));
  }
}
