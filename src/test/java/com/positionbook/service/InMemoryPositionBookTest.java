package com.positionbook.service;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.CANCEL;
import static com.positionbook.model.Action.SELL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.positionbook.model.Action;
import com.positionbook.model.PositionKey;
import com.positionbook.model.PositionSnapshot;
import com.positionbook.model.TradeEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryPositionBookTest {

  private static final PositionKey ACC1_SEC1 = new PositionKey("ACC1", "SEC1");
  private static final PositionKey ACC1_SECXYZ = new PositionKey("ACC1", "SECXYZ");
  private static final PositionKey ACC2_SECXYZ = new PositionKey("ACC2", "SECXYZ");

  private final PositionBook book = new InMemoryPositionBook();

  private static TradeEvent event(long id, Action action, String account, String security, long qty) {
    return new TradeEvent(id, action, account, security, qty);
  }

  private static TradeEvent event(long id, Action action, long quantity) {
    return event(id, action, "ACC1", "SEC1", quantity);
  }

  // ---- Processing trades ----

  @Test
  void givenEmptyBook_whenBuyProcessed_thenPositionCreatedWithQuantityAndEvent() {
    // given
    TradeEvent buy = event(1, BUY, 100);

    // when
    PositionSnapshot result = book.process(buy);

    // then
    assertThat(result).isEqualTo(new PositionSnapshot(ACC1_SEC1, 100, List.of(buy)));
    assertThat(book.getPosition(ACC1_SEC1)).contains(result);
  }

  @Test
  void givenExistingPosition_whenTradeProcessed_thenQuantityAccumulatesAndResultReturned() {
    // given
    TradeEvent buy = event(10, BUY, 100);
    TradeEvent sell = event(11, SELL, 30);
    book.process(buy);

    // when
    PositionSnapshot result = book.process(sell);

    // then
    assertThat(result).isEqualTo(new PositionSnapshot(ACC1_SEC1, 70, List.of(buy, sell)));
  }

  @Test
  void givenTradesForDifferentKeys_whenProcessed_thenSeparatePositionsKept() {
    // given
    TradeEvent acc1Sec1 = event(3, BUY, "ACC1", "SEC1", 12);
    TradeEvent acc1SecXyz = event(4, BUY, "ACC1", "SECXYZ", 50);
    TradeEvent acc2SecXyz = event(5, BUY, "ACC2", "SECXYZ", 33);

    // when
    book.process(acc1Sec1);
    book.process(acc1SecXyz);
    book.process(acc2SecXyz);

    // then
    assertThat(book.getPosition(ACC1_SEC1))
        .contains(new PositionSnapshot(ACC1_SEC1, 12, List.of(acc1Sec1)));
    assertThat(book.getPosition(ACC1_SECXYZ))
        .contains(new PositionSnapshot(ACC1_SECXYZ, 50, List.of(acc1SecXyz)));
    assertThat(book.getPosition(ACC2_SECXYZ))
        .contains(new PositionSnapshot(ACC2_SECXYZ, 33, List.of(acc2SecXyz)));
  }

  @Test
  void givenProcessedTrade_whenIdenticalTradeResent_thenNothingChanges() {
    // given
    TradeEvent buy = event(1, BUY, 100);
    book.process(buy);

    // when
    PositionSnapshot result = book.process(event(1, BUY, 100));

    // then
    PositionSnapshot expected = new PositionSnapshot(ACC1_SEC1, 100, List.of(buy));
    assertThat(result).isEqualTo(expected);
    assertThat(book.getPosition(ACC1_SEC1)).contains(expected);
  }

  @Test
  void givenNullEvent_whenProcessed_thenThrowsNullPointer() {
    // given: no event

    // when / then
    assertThatThrownBy(() -> book.process(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("event must not be null");
  }

  // ---- Cancelling ----

  @Test
  void givenBuy_whenCancelled_thenQuantityReversedAndCancelRecordedAfterOriginal() {
    // given
    TradeEvent buy = event(21, BUY, 100);
    book.process(buy);

    // when
    PositionSnapshot result = book.process(event(21, CANCEL, 0));

    // then
    assertThat(result)
        .isEqualTo(new PositionSnapshot(ACC1_SEC1, 0, List.of(buy, event(21, CANCEL, 0))));
  }

  @Test
  void givenSell_whenCancelled_thenQuantityAddedBack() {
    // given
    book.process(event(10, BUY, 100));
    book.process(event(11, SELL, 50));

    // when
    PositionSnapshot result = book.process(event(11, CANCEL, 0));

    // then
    assertThat(result.quantity()).isEqualTo(100);
  }

  @Test
  void givenCancelWithOtherAccountSecurityAndQuantity_whenProcessed_thenAppliedToOriginalsPosition() {
    // given
    TradeEvent buy = event(21, BUY, 100);
    book.process(buy);

    // when
    PositionSnapshot result = book.process(event(21, CANCEL, "ACC9", "SEC9", 999));

    // then
    assertThat(result)
        .isEqualTo(new PositionSnapshot(ACC1_SEC1, 0, List.of(buy, event(21, CANCEL, 0))));
    assertThat(book.getPosition(new PositionKey("ACC9", "SEC9"))).isEmpty();
  }

  @Test
  void givenUnknownId_whenCancelProcessed_thenThrowsEventNotFoundAndNothingChanges() {
    // given
    TradeEvent buy = event(1, BUY, 100);
    book.process(buy);

    // when / then
    assertThatThrownBy(() -> book.process(event(99, CANCEL, 0)))
        .isInstanceOf(EventNotFoundException.class)
        .hasMessage("No buy or sell event with id 99 to cancel");
    assertThat(book.getAllPositions())
        .containsExactly(new PositionSnapshot(ACC1_SEC1, 100, List.of(buy)));
  }

  @Test
  void givenCancelledTrade_whenCancelledAgain_thenNothingChanges() {
    // given
    TradeEvent buy = event(21, BUY, 100);
    book.process(buy);
    book.process(event(21, CANCEL, 0));

    // when
    PositionSnapshot result = book.process(event(21, CANCEL, 0));

    // then
    assertThat(result)
        .isEqualTo(new PositionSnapshot(ACC1_SEC1, 0, List.of(buy, event(21, CANCEL, 0))));
  }

  @Test
  void givenSeveralPositions_whenTradeCancelled_thenOtherPositionsUntouched() {
    // given
    TradeEvent acc1Sec1 = event(1, BUY, "ACC1", "SEC1", 100);
    TradeEvent acc2SecXyz = event(2, BUY, "ACC2", "SECXYZ", 33);
    book.process(acc1Sec1);
    book.process(acc2SecXyz);

    // when
    book.process(event(1, CANCEL, 0));

    // then
    assertThat(book.getPosition(ACC2_SECXYZ))
        .contains(new PositionSnapshot(ACC2_SECXYZ, 33, List.of(acc2SecXyz)));
  }

  // ---- Queries ----

  @Test
  void givenNoEventsForKey_whenGetPosition_thenEmpty() {
    // given
    book.process(event(1, BUY, 100));

    // when
    var result = book.getPosition(ACC2_SECXYZ);

    // then
    assertThat(result).isEmpty();
  }

  @Test
  void givenProcessedTrades_whenGetPosition_thenSnapshotReturned() {
    // given
    TradeEvent buy = event(1, BUY, 100);
    TradeEvent sell = event(2, SELL, 40);
    book.process(buy);
    book.process(sell);

    // when
    var result = book.getPosition(ACC1_SEC1);

    // then
    assertThat(result).contains(new PositionSnapshot(ACC1_SEC1, 60, List.of(buy, sell)));
  }

  @Test
  void givenNullKey_whenGetPosition_thenThrowsNullPointer() {
    // given: no key

    // when / then
    assertThatThrownBy(() -> book.getPosition(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("key must not be null");
  }

  @Test
  void givenSeveralPositions_whenGetAllPositions_thenAllReturnedInAnyOrder() {
    // given
    TradeEvent acc1Sec1 = event(3, BUY, "ACC1", "SEC1", 12);
    TradeEvent acc1SecXyz = event(4, BUY, "ACC1", "SECXYZ", 50);
    TradeEvent acc2SecXyz = event(5, BUY, "ACC2", "SECXYZ", 33);
    book.process(acc1Sec1);
    book.process(acc1SecXyz);
    book.process(acc2SecXyz);

    // when
    List<PositionSnapshot> result = book.getAllPositions();

    // then
    assertThat(result)
        .containsExactlyInAnyOrder(
            new PositionSnapshot(ACC1_SEC1, 12, List.of(acc1Sec1)),
            new PositionSnapshot(ACC1_SECXYZ, 50, List.of(acc1SecXyz)),
            new PositionSnapshot(ACC2_SECXYZ, 33, List.of(acc2SecXyz)));
  }

  @Test
  void givenEmptyBook_whenGetAllPositions_thenEmptyList() {
    // given: a new book

    // when
    List<PositionSnapshot> result = book.getAllPositions();

    // then
    assertThat(result).isNotNull().isEmpty();
  }
}
