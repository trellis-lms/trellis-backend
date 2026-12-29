package io.trellis.identity.application.port;

import java.util.Locale;

/**
 * Sends user-action links, in the language of {@code locale}. Implementations must never log the
 * raw token or full link.
 */
public interface UserMailSender {
  /**
   * Carries no name: nobody has proven the address yet, so the mail must hold no text chosen by
   * whoever registered it.
   */
  void sendEmailVerification(String email, String token, Locale locale);

  void sendPasswordResetCode(String email, String displayName, String code, Locale locale);
}
