package io.trellis.learningcontent.domain.video.value;

/** How one piece is read; which fields are set depends on the {@link ReadingScript}. */
public record Readings(String kana, String pinyin, String zhuyin) {}
