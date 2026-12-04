package com.positionbook.service;

import com.positionbook.model.PositionKey;
import com.positionbook.model.PositionSnapshot;
import com.positionbook.model.TradeEvent;
import java.util.List;
import java.util.Optional;

/** Keeps the real-time position for every account and security, updated by trade events. */
public interface PositionBook {

  /**
   * Processes a trade event and returns the affected position as it stands afterwards.
   *
   * @throws EventNotFoundException if a cancel refers to an id with no buy or sell
   * @throws ArithmeticException if the position's quantity would overflow; nothing is changed
   */
  PositionSnapshot process(TradeEvent event);

  Optional<PositionSnapshot> getPosition(PositionKey key);

  List<PositionSnapshot> getAllPositions();
}
