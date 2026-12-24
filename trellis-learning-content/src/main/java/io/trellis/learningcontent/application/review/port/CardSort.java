package io.trellis.learningcontent.application.review.port;

/**
 * The word list's orders, as the web mock's: next due first (new cards last), newest first, most
 * forgotten first, by name.
 */
public enum CardSort {
  DUE,
  ADDED,
  LAPSES,
  NAME
}
