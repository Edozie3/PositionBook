package com.positionbook.model;

import static com.positionbook.model.Action.BUY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PositionSnapshotTest {

  private static final PositionKey ACC1_SEC1 = new PositionKey("ACC1", "SEC1");

  @Test
  void givenNullKey_whenCreated_thenThrowsNullPointer() {
    // given: no key

    // when / then
    assertThatThrownBy(() -> new PositionSnapshot(null, 0, List.of()))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("key must not be null");
  }

  @Test
  void givenNullEvents_whenCreated_thenThrowsNullPointer() {
    // given: no event list

    // when / then
    assertThatThrownBy(() -> new PositionSnapshot(ACC1_SEC1, 0, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("events must not be null");
  }

  @Test
  void givenMutableList_whenSourceChangedAfterCreation_thenSnapshotUnaffected() {
    // given
    TradeEvent buy = new TradeEvent(1, BUY, "ACC1", "SEC1", 100);
    List<TradeEvent> source = new ArrayList<>(List.of(buy));
    PositionSnapshot snapshot = new PositionSnapshot(ACC1_SEC1, 100, source);

    // when
    source.add(new TradeEvent(2, BUY, "ACC1", "SEC1", 50));

    // then
    assertThat(snapshot.events()).containsExactly(buy);
  }

  @Test
  void givenSnapshot_whenEventsModified_thenThrowsUnsupportedOperation() {
    // given
    PositionSnapshot snapshot =
        new PositionSnapshot(
            ACC1_SEC1, 100, List.of(new TradeEvent(1, BUY, "ACC1", "SEC1", 100)));

    // when / then
    assertThatThrownBy(() -> snapshot.events().add(new TradeEvent(2, BUY, "ACC1", "SEC1", 50)))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
