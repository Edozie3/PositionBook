package com.positionbook.model;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.CANCEL;
import static com.positionbook.model.Action.SELL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TradeEventTest {

  @Test
  void givenTrade_whenPositionKey_thenBuiltFromAccountAndSecurity() {
    // given
    TradeEvent trade = new TradeEvent(1, BUY, "ACC1", "SECXYZ", 50);

    // when
    PositionKey key = trade.positionKey();

    // then
    assertThat(key).isEqualTo(new PositionKey("ACC1", "SECXYZ"));
  }

  @ParameterizedTest
  @CsvSource({"BUY, 100, 100", "SELL, 50, -50"})
  void givenBuyOrSell_whenSignedQuantity_thenPositiveOrNegative(
      Action action, long quantity, long expected) {
    // given
    TradeEvent trade = new TradeEvent(1, action, "ACC1", "SEC1", quantity);

    // when
    long signed = trade.signedQuantity();

    // then
    assertThat(signed).isEqualTo(expected);
  }

  @Test
  void givenCancel_whenSignedQuantity_thenThrowsIllegalState() {
    // given
    TradeEvent cancel = new TradeEvent(21, CANCEL, "ACC1", "SEC1", 0);

    // when / then
    assertThatThrownBy(cancel::signedQuantity)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("cancel has no signed quantity");
  }

  @Test
  void givenNullAction_whenCreated_thenThrowsNullPointer() {
    // given: no action

    // when / then
    assertThatThrownBy(() -> new TradeEvent(1, null, "ACC1", "SEC1", 100))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("action must not be null");
  }

  @ParameterizedTest
  @ValueSource(longs = {0, -1, Long.MIN_VALUE})
  void givenNonPositiveId_whenCreated_thenThrowsIllegalArgument(long id) {
    // given: a non-positive id

    // when / then
    assertThatThrownBy(() -> new TradeEvent(id, BUY, "ACC1", "SEC1", 100))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("id must be positive");
  }

  @ParameterizedTest
  @CsvSource({"BUY, 0", "BUY, -1", "SELL, 0", "SELL, -1"})
  void givenZeroOrNegativeQuantity_whenTradeCreated_thenThrowsIllegalArgument(
      Action action, long quantity) {
    // given: a buy or sell with a non-positive quantity

    // when / then
    assertThatThrownBy(() -> new TradeEvent(1, action, "ACC1", "SEC1", quantity))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("invalid quantity " + quantity + " for " + action);
  }

  @ParameterizedTest
  @CsvSource(
      value = {
        "null,SEC1,java.lang.NullPointerException",
        "ACC1,null,java.lang.NullPointerException",
        "'',SEC1,java.lang.IllegalArgumentException",
        "' ',SEC1,java.lang.IllegalArgumentException",
        "ACC1,'',java.lang.IllegalArgumentException",
        "ACC1,' ',java.lang.IllegalArgumentException"
      },
      nullValues = "null",
      ignoreLeadingAndTrailingWhitespace = false)
  void givenNullOrBlankAccountOrSecurity_whenCreated_thenRejected(
      String account, String security, Class<? extends Exception> expectedException) {
    // given: a missing or blank account or security

    // when / then
    assertThatThrownBy(() -> new TradeEvent(1, BUY, account, security, 100))
        .isInstanceOf(expectedException);
  }

  @Test
  void givenTrade_whenCancellationOf_thenCancelHasOriginalsIdAccountSecurityAndZeroQuantity() {
    // given
    TradeEvent original = new TradeEvent(21, SELL, "ACC1", "SEC1", 100);

    // when
    TradeEvent cancellation = TradeEvent.cancellationOf(original);

    // then
    assertThat(cancellation).isEqualTo(new TradeEvent(21, CANCEL, "ACC1", "SEC1", 0));
  }

  @Test
  void givenCancel_whenCancellationOf_thenThrowsIllegalArgument() {
    // given
    TradeEvent cancel = new TradeEvent(21, CANCEL, "ACC1", "SEC1", 0);

    // when / then
    assertThatThrownBy(() -> TradeEvent.cancellationOf(cancel))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A cancel event cannot itself be cancelled");
  }

  @Test
  void givenNull_whenCancellationOf_thenThrowsNullPointer() {
    // given: no original event

    // when / then
    assertThatThrownBy(() -> TradeEvent.cancellationOf(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("original must not be null");
  }
}
