package io.trellis.identity.application.port;

import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.SealedPassword;

/** Seals the mail password bound to its server, so an edited row does not send it elsewhere. */
public interface MailSettingCipher {
  SealedPassword seal(
      String host, int port, MailSecurity security, String username, String password);

  String open(
      String host, int port, MailSecurity security, String username, SealedPassword password);
}
