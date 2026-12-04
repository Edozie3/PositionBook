package com.positionbook.api;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.CANCEL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.positionbook.api.dto.PositionResponse;
import com.positionbook.api.dto.TradeEventResponse;
import com.positionbook.model.PositionKey;
import com.positionbook.model.PositionSnapshot;
import com.positionbook.model.TradeEvent;
import com.positionbook.service.EventNotFoundException;
import com.positionbook.service.PositionBook;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(TradeEventController.class)
class TradeEventControllerTest {

  private static final String TRADE_EVENTS = "/api/v1/trade-events";
  private static final PositionKey ACC1_SEC1 = new PositionKey("ACC1", "SEC1");

  @Autowired private MockMvcTester mvc;

  @MockitoBean private PositionBook positionBook;

  private MvcTestResult post(String json) {
    return mvc.post()
        .uri(TRADE_EVENTS)
        .contentType(MediaType.APPLICATION_JSON)
        .content(json)
        .exchange();
  }

  @Test
  void givenValidBuy_whenPosted_thenProcessedAndPositionReturned() {
    // given
    TradeEvent buy = new TradeEvent(1, BUY, "ACC1", "SEC1", 100);
    given(positionBook.process(buy)).willReturn(new PositionSnapshot(ACC1_SEC1, 100, List.of(buy)));

    // when
    MvcTestResult result =
        post(
            """
            {"id": 1, "action": "BUY", "account": "ACC1", "security": "SEC1", "quantity": 100}
            """);

    // then
    assertThat(result)
        .hasStatusOk()
        .bodyJson()
        .convertTo(PositionResponse.class)
        .isEqualTo(
            new PositionResponse(
                "ACC1", "SEC1", 100, List.of(new TradeEventResponse(1, BUY, "ACC1", "SEC1", 100))));
    then(positionBook).should().process(buy);
  }

  @Test
  void givenCancelWithoutQuantity_whenPosted_thenProcessedWithZeroQuantity() {
    // given
    TradeEvent cancel = new TradeEvent(21, CANCEL, "ACC1", "SEC1", 0);
    given(positionBook.process(cancel)).willReturn(new PositionSnapshot(ACC1_SEC1, 0, List.of()));

    // when
    MvcTestResult result =
        post(
            """
            {"id": 21, "action": "CANCEL", "account": "ACC1", "security": "SEC1"}
            """);

    // then
    assertThat(result).hasStatusOk();
    then(positionBook).should().process(cancel);
  }

  @Test
  void givenInvalidFields_whenPosted_thenBadRequestAndNotProcessed() {
    // given
    String invalid =
        """
        {"id": 0, "action": "BUY", "account": "acc1", "security": "SEC 1", "quantity": -5}
        """;

    // when
    MvcTestResult result = post(invalid);

    // then
    assertThat(result)
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    then(positionBook).shouldHaveNoInteractions();
  }

  @Test
  void givenMissingAction_whenPosted_thenBadRequest() {
    // given
    String noAction =
        """
        {"id": 1, "account": "ACC1", "security": "SEC1", "quantity": 100}
        """;

    // when
    MvcTestResult result = post(noAction);

    // then
    assertThat(result)
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    then(positionBook).shouldHaveNoInteractions();
  }

  @Test
  void givenMalformedJson_whenPosted_thenBadRequest() {
    // given
    String malformed = "{\"id\": 1, \"action\": \"BUY\",";

    // when
    MvcTestResult result = post(malformed);

    // then
    assertThat(result)
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    then(positionBook).shouldHaveNoInteractions();
  }

  @Test
  void givenUnknownAction_whenPosted_thenBadRequest() {
    // given
    String unknownAction =
        """
        {"id": 1, "action": "HOLD", "account": "ACC1", "security": "SEC1", "quantity": 100}
        """;

    // when
    MvcTestResult result = post(unknownAction);

    // then
    assertThat(result)
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    then(positionBook).shouldHaveNoInteractions();
  }

  @Test
  void givenCancelForUnknownEvent_whenPosted_thenUnprocessableContent() {
    // given
    given(positionBook.process(any())).willThrow(new EventNotFoundException(99));

    // when
    MvcTestResult result =
        post(
            """
            {"id": 99, "action": "CANCEL", "account": "ACC1", "security": "SEC1"}
            """);

    // then
    assertThat(result)
        .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
        .bodyJson()
        .extractingPath("$.detail")
        .isEqualTo("No buy or sell event with id 99 to cancel");
  }
}
