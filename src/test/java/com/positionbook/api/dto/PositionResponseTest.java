package com.positionbook.api.dto;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.CANCEL;
import static org.assertj.core.api.Assertions.assertThat;

import com.positionbook.model.PositionKey;
import com.positionbook.model.PositionSnapshot;
import com.positionbook.model.TradeEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class PositionResponseTest {

  @Test
  void givenSnapshot_whenMappedToResponse_thenKeyQuantityAndEventsInOrder() {
    // given
    TradeEvent buy = new TradeEvent(21, BUY, "ACC1", "SEC1", 100);
    TradeEvent cancel = new TradeEvent(21, CANCEL, "ACC1", "SEC1", 0);
    TradeEvent secondBuy = new TradeEvent(22, BUY, "ACC1", "SEC1", 5);
    PositionSnapshot snapshot =
        new PositionSnapshot(new PositionKey("ACC1", "SEC1"), 5, List.of(buy, cancel, secondBuy));

    // when
    PositionResponse response = PositionResponse.from(snapshot);

    // then
    assertThat(response)
        .isEqualTo(
            new PositionResponse(
                "ACC1",
                "SEC1",
                5,
                List.of(
                    new TradeEventResponse(21, BUY, "ACC1", "SEC1", 100),
                    new TradeEventResponse(21, CANCEL, "ACC1", "SEC1", 0),
                    new TradeEventResponse(22, BUY, "ACC1", "SEC1", 5))));
  }

  @Test
  void givenTradeEvent_whenMappedToResponse_thenAllFieldsCopied() {
    // given
    TradeEvent event = new TradeEvent(4, BUY, "ACC1", "SECXYZ", 50);

    // when
    TradeEventResponse response = TradeEventResponse.from(event);

    // then
    assertThat(response).isEqualTo(new TradeEventResponse(4, BUY, "ACC1", "SECXYZ", 50));
  }
}
