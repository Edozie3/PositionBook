package com.positionbook.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.positionbook.model.Action;
import com.positionbook.model.TradeEvent;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record TradeEventRequest(
    @NotNull @Positive Long id,
    @NotNull Action action,
    @NotNull @Pattern(regexp = IDENTIFIER, message = IDENTIFIER_MESSAGE) String account,
    @NotNull @Pattern(regexp = IDENTIFIER, message = IDENTIFIER_MESSAGE) String security,
    Long quantity) {

  /** Account and security identifiers, such as ACC1 or SECXYZ. Also used for path variables. */
  public static final String IDENTIFIER = "^[A-Z0-9]+$";
  public static final String IDENTIFIER_MESSAGE = "must be uppercase letters or digits";


  @JsonIgnore
  @AssertTrue(message = "quantity must be a positive whole number for a BUY or SELL")
  public boolean isQuantityValidForAction() {
    return action == null || !action.isTrade() || (quantity != null && quantity > 0);
  }

  /** Converts a validated request into a model event. */
  public TradeEvent toTradeEvent() {
    return new TradeEvent(id, action, account, security, action == Action.CANCEL ? 0 : quantity);
  }
}
