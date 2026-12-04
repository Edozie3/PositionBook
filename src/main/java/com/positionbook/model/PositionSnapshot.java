package com.positionbook.model;

import java.util.List;
import java.util.Objects;

/**
 * An immutable snapshot view of a {@link Position}.
 */
public record PositionSnapshot(PositionKey key, long quantity, List<TradeEvent> events) {

  public PositionSnapshot {
    Objects.requireNonNull(key, "key must not be null");
    events = List.copyOf(Objects.requireNonNull(events, "events must not be null"));
  }
}
