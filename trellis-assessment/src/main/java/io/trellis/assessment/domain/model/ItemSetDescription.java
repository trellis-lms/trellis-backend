package io.trellis.assessment.domain.model;

/**
 * The editable part of an item set; the command of both create and update. Checked by the
 * application's validation pipeline, not here, so every violation is reported at once.
 *
 * @param description optional
 * @param tag optional label, for example the language or the skill the set practises
 */
public record ItemSetDescription(String title, String description, String tag) {
  /** Limits shared with the database columns and the API contract. */
  public static final int TITLE_MAX = 200;

  public static final int DESCRIPTION_MAX = 2_000;
  public static final int TAG_MAX = 64;
}
