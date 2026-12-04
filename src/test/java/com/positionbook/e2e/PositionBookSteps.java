package com.positionbook.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.list;

import com.positionbook.api.dto.PositionResponse;
import com.positionbook.api.dto.TradeEventResponse;
import com.positionbook.model.Action;
import io.cucumber.java.DataTableType;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

public class PositionBookSteps {

  record PositionRow(String account, String security, long quantity) {}

  private final MockMvcTester mvc;
  private MvcTestResult lastResult;

  public PositionBookSteps(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @DataTableType
  public TradeEventResponse tradeEvent(Map<String, String> row) {
    return new TradeEventResponse(
        Long.parseLong(row.get("id")),
        Action.valueOf(row.get("action")),
        row.get("account"),
        row.get("security"),
        Long.parseLong(row.get("quantity")));
  }

  @DataTableType
  public PositionRow position(Map<String, String> row) {
    return new PositionRow(
        row.get("account"), row.get("security"), Long.parseLong(row.get("quantity")));
  }

  @When("the following trade events are received:")
  public void theFollowingTradeEventsAreReceived(List<TradeEventResponse> events) {
    for (TradeEventResponse event : events) {
      assertThat(post(event)).as("processing event %s", event).hasStatusOk();
    }
  }

  @When("the trade event {string} is received")
  public void theTradeEventIsReceived(String event) {
    String[] fields = event.split(" ");
    lastResult =
        post(
            new TradeEventResponse(
                Long.parseLong(fields[0]),
                Action.valueOf(fields[1]),
                fields[2],
                fields[3],
                Long.parseLong(fields[4])));
  }

  @Then("the event is rejected with status {int} and detail {string}")
  public void theEventIsRejected(int status, String detail) {
    assertThat(lastResult)
        .hasStatus(status)
        .bodyJson()
        .extractingPath("$.detail")
        .isEqualTo(detail);
  }

  @Then("the positions are:")
  public void thePositionsAre(List<PositionRow> expected) {
    assertThat(mvc.get().uri("/api/v1/positions").exchange())
        .hasStatusOk()
        .bodyJson()
        .convertTo(list(PositionResponse.class))
        .extracting(p -> new PositionRow(p.account(), p.security(), p.quantity()))
        .containsExactlyInAnyOrderElementsOf(expected);
  }

  @Then("the drilldown for {word} {word} is:")
  public void theDrilldownIs(String account, String security, List<TradeEventResponse> expected) {
    assertThat(mvc.get().uri("/api/v1/positions/{account}/{security}", account, security).exchange())
        .hasStatusOk()
        .bodyJson()
        .convertTo(PositionResponse.class)
        .extracting(PositionResponse::events, list(TradeEventResponse.class))
        .containsExactlyElementsOf(expected);
  }

  private MvcTestResult post(TradeEventResponse event) {
    String json =
        """
        {"id": %d, "action": "%s", "account": "%s", "security": "%s", "quantity": %d}
        """
            .formatted(
                event.id(), event.action(), event.account(), event.security(), event.quantity());
    return mvc.post()
        .uri("/api/v1/trade-events")
        .contentType(MediaType.APPLICATION_JSON)
        .content(json)
        .exchange();
  }
}
