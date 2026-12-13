package io.trellis.identity.application.view;

public record IdentityMailClaim(Long id, int attempt, String keyVersion, String payload) {
  @Override
  public String toString() {
    return "IdentityMailClaim[id=" + id + "]";
  }
}
