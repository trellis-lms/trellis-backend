package io.trellis.app.platform.domain.seo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.util.List;
import java.util.stream.IntStream;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SeoSettingTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "  abc_DEF-1.2=  ",
        "<meta name=\"google-site-verification\" content=\"abc_DEF-1.2=\" />",
        "<META content='abc_DEF-1.2=' name='Google-Site-Verification'>"
      })
  void keepsOnlyTheVerificationCode(final String pasted) {
    // When
    val setting = google(pasted).validated();

    // Then
    assertEquals("abc_DEF-1.2=", setting.googleSiteVerification());
  }

  @Test
  void readsAPastedBingTag() {
    // Given
    val draft = setting("", "<meta name=\"msvalidate.01\" content=\"B1NG\" />", List.of());

    // When & Then
    assertEquals("B1NG", draft.validated().bingSiteVerification());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "has space",
        "<meta name=\"msvalidate.01\" content=\"B1NG\" />",
        "<meta name=\"google-site-verification\" />",
        "<meta name=\"google-site-verification\" content=\"a\"><script></script>"
      })
  void rejectsWhatIsNotAGoogleCode(final String value) {
    assertEquals(List.of("googleSiteVerification:INVALID_FORMAT"), violations(google(value)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"description", "Robots", "viewport", "og:image", "charset"})
  void rejectsTagsTheSiteWritesItself(final String key) {
    assertEquals(List.of("extraMetaTags[0].key:RESERVED"), violations(tags(tag(key, "x"))));
  }

  @Test
  void rejectsBadKeysAndContent() {
    // Given
    val draft = tags(tag("bad key", "ok"), tag("yandex-verification", "a<b"), tag("zalo", "  "));

    // When & Then
    assertEquals(
        List.of(
            "extraMetaTags[0].key:INVALID_FORMAT",
            "extraMetaTags[1].content:INVALID_FORMAT",
            "extraMetaTags[2].content:REQUIRED"),
        violations(draft));
  }

  @Test
  void rejectsTooManyTags() {
    // Given
    val many = IntStream.range(0, 21).mapToObj(i -> tag("key" + i, "x")).toList();

    // When & Then
    assertEquals(List.of("extraMetaTags:TOO_MANY"), violations(setting("", "", many)));
  }

  @Test
  void reportsEveryLengthByFieldAndAcceptsTheLimits() {
    // Given
    val atLimit = new SeoLocaleText("t".repeat(70), "d".repeat(170));
    val over = new SeoLocaleText("t".repeat(71), "d".repeat(171));

    // When
    val accepted = locales(atLimit, atLimit, atLimit).validated();
    val rejected = violations(locales(atLimit, over, over));

    // Then
    assertEquals(atLimit, accepted.locales().zh());
    assertEquals(
        List.of(
            "locales.en.title:TOO_LONG",
            "locales.en.description:TOO_LONG",
            "locales.zh.title:TOO_LONG",
            "locales.zh.description:TOO_LONG"),
        rejected);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "http://example.test/a.png",
        "/a.png",
        "https://user@example.test/a.png",
        "https://exa mple.test/a.png"
      })
  void rejectsShareImagesThatAreNotAbsoluteHttps(final String url) {
    assertEquals(List.of("defaultShareImageUrl:INVALID_FORMAT"), violations(image(url)));
  }

  private static List<String> violations(final SeoSetting draft) {
    return assertThrows(ValidationException.class, draft::validated).violations().stream()
        .map(SeoSettingTest::describe)
        .toList();
  }

  private static String describe(final Violation violation) {
    return violation.field() + ":" + violation.code();
  }

  private static ExtraMetaTag tag(final String key, final String content) {
    return new ExtraMetaTag(MetaTagAttribute.NAME, key, content);
  }

  private static SeoSetting google(final String value) {
    return setting(value, "", List.of());
  }

  private static SeoSetting tags(final ExtraMetaTag... tags) {
    return setting("", "", List.of(tags));
  }

  private static SeoSetting setting(
      final String google, final String bing, final List<ExtraMetaTag> tags) {
    val blank = SeoSetting.defaults();
    return new SeoSetting(google, bing, tags, true, blank.locales(), "");
  }

  private static SeoSetting locales(
      final SeoLocaleText vi, final SeoLocaleText en, final SeoLocaleText zh) {
    return new SeoSetting("", "", List.of(), true, new SeoLocales(vi, en, zh), "");
  }

  private static SeoSetting image(final String url) {
    return new SeoSetting("", "", List.of(), true, SeoSetting.defaults().locales(), url);
  }
}
