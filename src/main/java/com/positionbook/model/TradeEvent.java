package com.positionbook.model;

import java.util.Objects;

/**
 * An event received by the position book: a buy, a sell, or the cancellation of an earlier event
 * with the same id.
 */
public record TradeEvent(long id, Action action, String account, String security, long quantity) {

  public TradeEvent {
    Objects.requireNonNull(action, "action must not be null");
    if (id <= 0) {
      throw new IllegalArgumentException("id must be positive");
    }
    if (action.isTrade() && quantity <= 0) {
      throw new IllegalArgumentException("invalid quantity " + quantity + " for " + action);
    }
    new PositionKey(account, security);
  }

  /** The position this event belongs to. */
  public PositionKey positionKey() {
    return new PositionKey(account, security);
  }

  /**
   * The change this event makes to its position: {@code +quantity} for a buy, {@code -quantity}
   * for a sell.
   *
   * @throws IllegalStateException if this event is a cancel
   */
  public long signedQuantity() {
    return action.signedQuantity(quantity);
  }

  /**
   * Derives the cancel event from the original trade event as the cancel event's details
   * are meaningless.
   *
   * @throws IllegalArgumentException if {@code original} is itself a cancel
   */
  public static TradeEvent cancellationOf(TradeEvent original) {
    Objects.requireNonNull(original, "original must not be null");
    if (!original.action().isTrade()) {
      throw new IllegalArgumentException("A cancel event cannot itself be cancelled");
    }
    return new TradeEvent(
        original.id(), Action.CANCEL, original.account(), original.security(), 0);
  }
}
