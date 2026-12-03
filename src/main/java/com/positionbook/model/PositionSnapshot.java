package com.positionbook.model;

import java.util.List;
import java.util.Objects;

/**
 * An immutable, point-in-time view of a {@link Position}: the quantity and the event history as
 * they were at the same moment. This is what readers receive; it never changes after creation.
 */
public record PositionSnapshot(PositionKey key, long quantity, List<TradeEvent> events) {

  public PositionSnapshot {
    Objects.requireNonNull(key, "key must not be null");
    events = List.copyOf(Objects.requireNonNull(events, "events must not be null"));
  }
}
