package com.positionbook.api;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.SELL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.positionbook.api.dto.PositionResponse;
import com.positionbook.api.dto.TradeEventResponse;
import com.positionbook.model.PositionKey;
import com.positionbook.model.PositionSnapshot;
import com.positionbook.model.TradeEvent;
import com.positionbook.service.PositionBook;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(PositionController.class)
class PositionControllerTest {

  private static final String POSITIONS = "/api/v1/positions";
  private static final PositionKey ACC1_SEC1 = new PositionKey("ACC1", "SEC1");

  @Autowired private MockMvcTester mvc;

  @MockitoBean private PositionBook positionBook;

  @Test
  void givenKnownPosition_whenRequested_thenPositionReturned() {
    // given
    TradeEvent buy = new TradeEvent(10, BUY, "ACC1", "SEC1", 100);
    TradeEvent sell = new TradeEvent(11, SELL, "ACC1", "SEC1", 50);
    given(positionBook.getPosition(ACC1_SEC1))
        .willReturn(Optional.of(new PositionSnapshot(ACC1_SEC1, 50, List.of(buy, sell))));

    // when
    MvcTestResult result = mvc.get().uri(POSITIONS + "/ACC1/SEC1").exchange();

    // then
    assertThat(result)
        .hasStatusOk()
        .bodyJson()
        .convertTo(PositionResponse.class)
        .isEqualTo(
            new PositionResponse(
                "ACC1",
                "SEC1",
                50,
                List.of(
                    new TradeEventResponse(10, BUY, "ACC1", "SEC1", 100),
                    new TradeEventResponse(11, SELL, "ACC1", "SEC1", 50))));
  }

  @Test
  void givenUnknownPosition_whenRequested_thenNotFound() {
    // given
    PositionKey unknown = new PositionKey("ACC2", "SEC9");
    given(positionBook.getPosition(unknown)).willReturn(Optional.empty());

    // when
    MvcTestResult result = mvc.get().uri(POSITIONS + "/ACC2/SEC9").exchange();

    // then
    assertThat(result)
        .hasStatus(HttpStatus.NOT_FOUND)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
        .bodyJson()
        .extractingPath("$.detail")
        .isEqualTo("No position for ACC2 SEC9");
  }

  @ParameterizedTest
  @ValueSource(strings = {"acc1/SEC1", "ACC1/sec1", "ACC.1/SEC1"})
  void givenInvalidPathVariable_whenRequested_thenBadRequestAndBookNotQueried(String path) {
    // given: an account or security that is not uppercase letters and digits

    // when
    MvcTestResult result = mvc.get().uri(POSITIONS + "/" + path).exchange();

    // then
    assertThat(result)
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    then(positionBook).shouldHaveNoInteractions();
  }

  @Test
  void givenPositions_whenAllRequested_thenAllReturned() {
    // given
    TradeEvent acc1Sec1 = new TradeEvent(3, BUY, "ACC1", "SEC1", 12);
    TradeEvent acc2SecXyz = new TradeEvent(5, BUY, "ACC2", "SECXYZ", 33);
    given(positionBook.getAllPositions())
        .willReturn(
            List.of(
                new PositionSnapshot(ACC1_SEC1, 12, List.of(acc1Sec1)),
                new PositionSnapshot(new PositionKey("ACC2", "SECXYZ"), 33, List.of(acc2SecXyz))));

    // when
    MvcTestResult result = mvc.get().uri(POSITIONS).exchange();

    // then
    assertThat(result)
        .hasStatusOk()
        .bodyJson()
        .convertTo(list(PositionResponse.class))
        .containsExactlyInAnyOrder(
            new PositionResponse(
                "ACC1", "SEC1", 12, List.of(new TradeEventResponse(3, BUY, "ACC1", "SEC1", 12))),
            new PositionResponse(
                "ACC2",
                "SECXYZ",
                33,
                List.of(new TradeEventResponse(5, BUY, "ACC2", "SECXYZ", 33))));
  }

  @Test
  void givenNoPositions_whenAllRequested_thenEmptyList() {
    // given
    given(positionBook.getAllPositions()).willReturn(List.of());

    // when
    MvcTestResult result = mvc.get().uri(POSITIONS).exchange();

    // then
    assertThat(result).hasStatusOk().bodyJson().isEqualTo("[]");
  }
}
