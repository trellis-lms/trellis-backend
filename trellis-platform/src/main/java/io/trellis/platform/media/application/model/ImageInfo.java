package io.trellis.platform.media.application.model;

/**
 * What the first bytes of a picture say: its real type and, when the header holds them, its size.
 */
public record ImageInfo(String contentType, Integer width, Integer height) {}
