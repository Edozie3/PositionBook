package com.positionbook.api;

import static com.positionbook.api.dto.TradeEventRequest.IDENTIFIER;
import static com.positionbook.api.dto.TradeEventRequest.IDENTIFIER_MESSAGE;

import com.positionbook.api.dto.PositionResponse;
import com.positionbook.model.PositionKey;
import com.positionbook.service.PositionBook;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/positions")
public class PositionController {

  private final PositionBook positionBook;

  public PositionController(PositionBook positionBook) {
    this.positionBook = positionBook;
  }

  @GetMapping
  public List<PositionResponse> getAllPositions() {
    return positionBook.getAllPositions().stream().map(PositionResponse::from).toList();
  }

  @GetMapping("/{account}/{security}")
  public PositionResponse getPosition(
      @PathVariable @Pattern(regexp = IDENTIFIER, message = IDENTIFIER_MESSAGE) String account,
      @PathVariable @Pattern(regexp = IDENTIFIER, message = IDENTIFIER_MESSAGE) String security) {
    return positionBook
        .getPosition(new PositionKey(account, security))
        .map(PositionResponse::from)
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No position for " + account + " " + security));
  }
}
