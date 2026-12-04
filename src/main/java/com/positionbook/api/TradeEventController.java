package com.positionbook.api;

import com.positionbook.api.dto.PositionResponse;
import com.positionbook.api.dto.TradeEventRequest;
import com.positionbook.service.PositionBook;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trade-events")
public class TradeEventController {

  private final PositionBook positionBook;

  public TradeEventController(PositionBook positionBook) {
    this.positionBook = positionBook;
  }

  /** Processes one event and returns the affected position as it now stands. */
  @PostMapping
  public PositionResponse process(@Valid @RequestBody TradeEventRequest request) {
    return PositionResponse.from(positionBook.process(request.toTradeEvent()));
  }
}
