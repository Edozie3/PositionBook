package com.positionbook.api.dto;

import com.positionbook.model.PositionSnapshot;
import java.util.List;

/**
 * A position's details (account, security and quantity) as well as the drilldown, which consists
 * of the position's event history.
 */
public record PositionResponse(
    String account, String security, long quantity, List<TradeEventResponse> events) {

  public static PositionResponse from(PositionSnapshot snapshot) {
    return new PositionResponse(
        snapshot.key().account(),
        snapshot.key().security(),
        snapshot.quantity(),
        snapshot.events().stream().map(TradeEventResponse::from).toList());
  }
}
