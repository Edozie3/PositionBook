package com.positionbook.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * The real-time position for an account and security consisting of the net quantity held and
 * ordered event history.
 */
public final class Position {

  private final PositionKey key;
  private final ReadWriteLock lock = new ReentrantReadWriteLock();
  private final Lock readLock = lock.readLock();
  private final Lock writeLock = lock.writeLock();

  private long quantity;
  private final List<TradeEvent> events = new ArrayList<>();

  public Position(PositionKey key) {
    this.key = Objects.requireNonNull(key, "key must not be null");
  }

  public PositionKey key() {
    return key;
  }

  /**
   * Applies a buy or sell to this position.
   *
   * @throws IllegalArgumentException if the trade is a cancel or belongs to another position
   * @throws ArithmeticException if the quantity would overflow a {@code long};
   */
  public void apply(TradeEvent trade) {
    Objects.requireNonNull(trade, "trade must not be null");
    if (!trade.action().isTrade()) {
      throw new IllegalArgumentException("Use cancel(original) to apply a cancel");
    }
    requireSameKey(trade);

    writeLock.lock();
    try {
      long updated = Math.addExact(quantity, trade.signedQuantity());
      events.add(trade);
      quantity = updated;
    } finally {
      writeLock.unlock();
    }
  }

  /**
   * Cancels an earlier trade on this position: reverses its quantity and records the cancel event
   * in the history.
   *
   * @throws IllegalArgumentException if the original is a cancel or belongs to another position
   * @throws ArithmeticException if the quantity would overflow a {@code long};
   */
  public void cancel(TradeEvent original) {
    TradeEvent cancellation = TradeEvent.cancellationOf(original);
    requireSameKey(original);

    writeLock.lock();
    try {
      long updated = Math.subtractExact(quantity, original.signedQuantity());
      events.add(cancellation);
      quantity = updated;
    } finally {
      writeLock.unlock();
    }
  }

  /** A consistent, immutable copy of the quantity and history, safe to share and serialise. */
  public PositionSnapshot snapshot() {
    readLock.lock();
    try {
      return new PositionSnapshot(key, quantity, List.copyOf(events));
    } finally {
      readLock.unlock();
    }
  }

  @Override
  public String toString() {
    return snapshot().toString();
  }

  private void requireSameKey(TradeEvent event) {
    if (!key.equals(event.positionKey())) {
      throw new IllegalArgumentException(
          "Event " + event.id() + " belongs to " + event.positionKey() + ", not " + key);
    }
  }
}
