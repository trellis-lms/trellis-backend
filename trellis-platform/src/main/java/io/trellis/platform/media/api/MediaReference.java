package io.trellis.platform.media.api;

/** One use of a picture: the owner that shows it and the field it sits in. */
public record MediaReference(MediaOwner owner, MediaField field) {}
