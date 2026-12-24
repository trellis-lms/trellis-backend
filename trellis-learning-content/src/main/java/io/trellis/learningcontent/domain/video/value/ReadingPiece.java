package io.trellis.learningcontent.domain.video.value;

/**
 * A part of a caption line. There are no offsets: the pieces of a line joined together are its
 * text.
 *
 * @param readings null for a piece that has no reading
 * @param uncertain the reading may be wrong
 */
public record ReadingPiece(String text, Readings readings, boolean uncertain) {}
