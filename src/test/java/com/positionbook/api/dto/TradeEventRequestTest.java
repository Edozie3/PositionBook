package com.positionbook.api.dto;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.CANCEL;
import static com.positionbook.model.Action.SELL;
import static org.assertj.core.api.Assertions.assertThat;

import com.positionbook.model.Action;
import com.positionbook.model.TradeEvent;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TradeEventRequestTest {

  private static ValidatorFactory factory;
  private static Validator validator;

  @BeforeAll
  static void createValidator() {
    factory = Validation.buildDefaultValidatorFactory();
    validator = factory.getValidator();
  }

  @AfterAll
  static void closeValidator() {
    factory.close();
  }

  private static TradeEventRequest request(
      Long id, Action action, String account, String security, Long quantity) {
    return new TradeEventRequest(id, action, account, security, quantity);
  }

  @Test
  void givenValidBuy_whenValidated_thenNoViolations() {
    // given
    TradeEventRequest buy = request(1L, BUY, "ACC1", "SEC1", 100L);

    // when
    Set<ConstraintViolation<TradeEventRequest>> violations = validator.validate(buy);

    // then
    assertThat(violations).isEmpty();
  }

  @Test
  void givenCancelWithoutQuantity_whenValidated_thenNoViolations() {
    // given
    TradeEventRequest cancel = request(21L, CANCEL, "ACC1", "SEC1", null);

    // when
    Set<ConstraintViolation<TradeEventRequest>> violations = validator.validate(cancel);

    // then
    assertThat(violations).isEmpty();
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(longs = {0, -1})
  void givenMissingOrNonPositiveId_whenValidated_thenIdViolation(Long id) {
    // given
    TradeEventRequest invalidId = request(id, BUY, "ACC1", "SEC1", 100L);

    // when
    Set<ConstraintViolation<TradeEventRequest>> violations = validator.validate(invalidId);

    // then
    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsExactly("id");
  }

  @Test
  void givenMissingAction_whenValidated_thenActionViolation() {
    // given
    TradeEventRequest noAction = request(1L, null, "ACC1", "SEC1", 100L);

    // when
    Set<ConstraintViolation<TradeEventRequest>> violations = validator.validate(noAction);

    // then
    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsExactly("action");
  }

  static Stream<Arguments> invalidIdentifiers() {
    return Stream.of(null, "", "acc1", "SEC 1", "BRK.B")
        .flatMap(value -> Stream.of(Arguments.of("account", value), Arguments.of("security", value)));
  }

  @ParameterizedTest
  @CsvSource(value = {"BUY, null", "BUY, 0", "BUY, -5", "SELL, null", "SELL, 0", "SELL, -5"}, nullValues = "null")
  void givenTradeWithMissingZeroOrNegativeQuantity_whenValidated_thenQuantityViolation(
      Action action, Long quantity) {
    // given
    TradeEventRequest trade = request(1L, action, "ACC1", "SEC1", quantity);

    // when
    Set<ConstraintViolation<TradeEventRequest>> violations = validator.validate(trade);

    // then
    assertThat(violations)
        .singleElement()
        .satisfies(
            violation -> {
              assertThat(violation.getPropertyPath()).hasToString("quantityValidForAction");
              assertThat(violation.getMessage())
                  .isEqualTo("quantity must be a positive whole number for a BUY or SELL");
            });
  }

  @Test
  void givenValidRequest_whenToTradeEvent_thenFieldsMapped() {
    // given
    TradeEventRequest sell = request(11L, SELL, "ACC1", "SECXYZ", 50L);

    // when
    TradeEvent event = sell.toTradeEvent();

    // then
    assertThat(event).isEqualTo(new TradeEvent(11, SELL, "ACC1", "SECXYZ", 50));
  }
}
