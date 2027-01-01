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

  /** The link that moves an account to this address. Carries no name, as above. */
  void sendEmailChangeVerification(String email, String token, Locale locale);

  void sendPasswordResetCode(String email, String displayName, String code, Locale locale);

  /**
   * The code with which the owner of a mailbox chooses the password of an account that never
   * confirmed it. Carries no name, for the same reason as the verification link.
   */
  void sendFinishSignUpCode(String email, String code, Locale locale);

  /**
   * Tells the owner of an account that someone tried to register its address, and how to sign in.
   * {@code noticeToken} is never mailed; it ties the queued mail to its row.
   */
  void sendAccountExistsNotice(
      String email, String displayName, boolean googleOnly, String noticeToken, Locale locale);

  /**
   * Tells the owner of an account that an administrator set its password. Carries no password;
   * {@code noticeToken} is never mailed and only ties the queued mail to its row.
   */
  void sendPasswordSetNotice(String email, String displayName, String noticeToken, Locale locale);
}
