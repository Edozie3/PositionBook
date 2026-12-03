package com.positionbook.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PositionKeyTest {

  @Test
  void givenSameAccountAndSecurity_whenCompared_thenEqualWithSameHashCode() {
    // given
    PositionKey first = new PositionKey("ACC1", "SEC1");
    PositionKey second = new PositionKey("ACC1", "SEC1");

    // when
    boolean equal = first.equals(second);

    // then
    assertThat(equal).isTrue();
    assertThat(first).hasSameHashCodeAs(second);
  }

  @ParameterizedTest
  @CsvSource({"ACC2, SEC1", "ACC1, SECXYZ", "ACC2, SECXYZ"})
  void givenDifferentAccountOrSecurity_whenCompared_thenNotEqual(String account, String security) {
    // given
    PositionKey key = new PositionKey("ACC1", "SEC1");
    PositionKey other = new PositionKey(account, security);

    // when
    boolean equal = key.equals(other);

    // then
    assertThat(equal).isFalse();
  }

  @ParameterizedTest
  @CsvSource(
      value = {"null, SEC1, account", "ACC1, null, security"},
      nullValues = "null")
  void givenNullAccountOrSecurity_whenCreated_thenThrowsNullPointer(
      String account, String security, String field) {
    // given: a null account or security

    // when / then
    assertThatThrownBy(() -> new PositionKey(account, security))
        .isInstanceOf(NullPointerException.class)
        .hasMessage(field + " must not be null");
  }

  @ParameterizedTest
  @CsvSource(
      value = {"'',SEC1", "' ',SEC1", "'\t',SEC1", "ACC1,''", "ACC1,' '", "ACC1,'\t'"},
      ignoreLeadingAndTrailingWhitespace = false)
  void givenBlankAccountOrSecurity_whenCreated_thenThrowsIllegalArgument(
      String account, String security) {
    // given: a blank account or security

    // when / then
    assertThatThrownBy(() -> new PositionKey(account, security))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("account and security must not be blank");
  }
}
