package com.positionbook.service;

import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.PositionSnapshot;
import com.positionbook.model.TradeEvent;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Service;

/**
 * Thread-safe, in-memory {@link PositionBook}.
 */
@Service
public class InMemoryPositionBook implements PositionBook {

  private final ConcurrentMap<PositionKey, Position> positions = new ConcurrentHashMap<>();

  private final ConcurrentMap<Long, TradeEvent> tradesById = new ConcurrentHashMap<>();

  /** Ids of trades that have been cancelled. */
  private final Set<Long> cancelledIds = ConcurrentHashMap.newKeySet();

  @Override
  public PositionSnapshot process(TradeEvent event) {
    Objects.requireNonNull(event, "event must not be null");
    return event.action().isTrade() ? processTrade(event) : processCancel(event);
  }

  @Override
  public Optional<PositionSnapshot> getPosition(PositionKey key) {
    Objects.requireNonNull(key, "key must not be null");
    return Optional.ofNullable(positions.get(key)).map(Position::snapshot);
  }

  @Override
  public List<PositionSnapshot> getAllPositions() {
    return positions.values().stream().map(Position::snapshot).toList();
  }

  private PositionSnapshot processTrade(TradeEvent trade) {
    Position updated =
        positions.compute(
            trade.positionKey(),
            (key, position) -> {
              TradeEvent existing = tradesById.putIfAbsent(trade.id(), trade);

              if (existing != null) {
                // In the case of a duplicate trade event do nothing.
                return position;
              }

              Position target = position != null ? position : new Position(key);
              try {
                target.apply(trade);
              } catch (RuntimeException e) {
                tradesById.remove(trade.id(), trade);
                throw e;
              }
              return target;
            });
    return updated.snapshot();
  }

  private PositionSnapshot processCancel(TradeEvent cancel) {
    TradeEvent original = tradesById.get(cancel.id());
    if (original == null) {
      throw new EventNotFoundException(cancel.id());
    }

    Position updated =
        positions.compute(
            original.positionKey(),
            (key, position) -> {
              if (cancelledIds.add(cancel.id())) {
                try {
                  position.cancel(original);
                } catch (RuntimeException e) {
                  cancelledIds.remove(cancel.id());
                  throw e;
                }
              }
              // Otherwise already cancelled: change nothing
              return position;
            });
    return updated.snapshot();
  }
}
