package io.trellis.identity.domain.mail;

/** A mail password encrypted by the key ring. */
public record SealedPassword(String keyId, byte[] nonce, byte[] ciphertext) {}
