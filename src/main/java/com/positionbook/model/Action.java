package com.positionbook.model;

/** The operation a {@link TradeEvent} represents. */
public enum Action {
  BUY,
  SELL,
  CANCEL;

  /** The effect a trade of the given quantity has on a position: positive for a buy, negative for a sell. */
  public long signedQuantity(long quantity) {
    return switch (this) {
      case BUY -> quantity;
      case SELL -> Math.negateExact(quantity);
      case CANCEL ->
          throw new IllegalStateException(
              "A cancel has no signed quantity; it reverses the event it cancels");
    };
  }

  public boolean isTrade() {
    return this != CANCEL;
  }
}
