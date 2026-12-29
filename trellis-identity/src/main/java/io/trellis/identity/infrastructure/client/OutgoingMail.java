package io.trellis.identity.infrastructure.client;

import org.springframework.mail.javamail.JavaMailSender;

/** The sender and the From address in force for the next mail. */
public interface OutgoingMail {
  Current current();

  record Current(JavaMailSender sender, String fromName, String fromAddress) {}
}
