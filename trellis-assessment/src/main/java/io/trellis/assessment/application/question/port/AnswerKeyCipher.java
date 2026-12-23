package io.trellis.assessment.application.question.port;

/**
 * Seals the answer key of one question revision. A sealed value is bound to its question and
 * revision number, so copying it onto another row does not open.
 */
public interface AnswerKeyCipher {

  Sealed seal(Long questionId, int number, String answerKey);

  String open(Long questionId, int number, Sealed sealed);

  record Sealed(String keyId, byte[] nonce, byte[] ciphertext) {}
}
