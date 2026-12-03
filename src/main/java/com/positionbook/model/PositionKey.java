package com.positionbook.model;

import java.util.Objects;

/** Identifies a position: the trading account and the security it holds. */
public record PositionKey(String account, String security) {

  public PositionKey {
    Objects.requireNonNull(account, "account must not be null");
    Objects.requireNonNull(security, "security must not be null");
    if (account.isBlank() || security.isBlank()) {
      throw new IllegalArgumentException("account and security must not be blank");
    }
  }
}
