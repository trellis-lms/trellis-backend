package io.trellis.platform.erasure;

/**
 * What one module holds about a person's account. Every module that stores something about a person
 * registers one of these; deleting an account runs all of them in the caller's transaction, so the
 * account is erased everywhere or nowhere. Table by table: docs/guide/personal-data.md.
 */
public interface AccountDataEraser {

  /** Whether the account has work or study data here, so its row has to be kept. */
  boolean holdsData(long userId);

  /**
   * Deletes or anonymises what this module holds about the account. Must run in the caller's
   * transaction.
   */
  void erase(ErasureSubject subject);
}
