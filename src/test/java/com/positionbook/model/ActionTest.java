package com.positionbook.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ActionTest {

  @Test
  void givenBuy_whenSignedQuantity_thenPositive() {
    // given
    Action action = Action.BUY;

    // when
    long signed = action.signedQuantity(100);

    // then
    assertThat(signed).isEqualTo(100);
  }

  @Test
  void givenSell_whenSignedQuantity_thenNegative() {
    // given
    Action action = Action.SELL;

    // when
    long signed = action.signedQuantity(100);

    // then
    assertThat(signed).isEqualTo(-100);
  }

  @ParameterizedTest
  @CsvSource({"BUY, true", "SELL, true", "CANCEL, false"})
  void givenAction_whenIsTrade_thenTrueOnlyForBuyAndSell(Action action, boolean expected) {
    // given: the action

    // when
    boolean isTrade = action.isTrade();

    // then
    assertThat(isTrade).isEqualTo(expected);
  }
}
