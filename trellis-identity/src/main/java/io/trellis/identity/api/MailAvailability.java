package io.trellis.identity.api;

/** Whether the backend has a mail server to send account mail through. */
public interface MailAvailability {
  boolean isMailAvailable();
}
