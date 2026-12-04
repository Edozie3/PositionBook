package com.positionbook.api.dto;

import com.positionbook.model.Action;
import com.positionbook.model.TradeEvent;

/** A single event in a position's drilldown. */
public record TradeEventResponse(
    long id, Action action, String account, String security, long quantity) {

  public static TradeEventResponse from(TradeEvent event) {
    return new TradeEventResponse(
        event.id(), event.action(), event.account(), event.security(), event.quantity());
  }
}
