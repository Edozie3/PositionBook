package com.positionbook.model;

import static com.positionbook.model.Action.BUY;
import static com.positionbook.model.Action.CANCEL;
import static com.positionbook.model.Action.SELL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class PositionTest {

  private static final PositionKey ACC1_SEC1 = new PositionKey("ACC1", "SEC1");
  private static final int THREADS = 8;
  private static final int TRADES_PER_THREAD = 10_000;

  private static TradeEvent event(long id, Action action, long quantity) {
    return new TradeEvent(id, action, "ACC1", "SEC1", quantity);
  }

  @Test
  void givenNullKey_whenCreated_thenThrowsNullPointer() {
    // given: no key

    // when / then
    assertThatThrownBy(() -> new Position(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("key must not be null");
  }

  @Test
  void givenEmptyPosition_whenBuyApplied_thenQuantityIncreasesAndEventIsRecorded() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent buy = event(1, BUY, 100);

    // when
    position.apply(buy);

    // then
    PositionSnapshot snapshot = position.snapshot();
    assertThat(snapshot.quantity()).isEqualTo(100);
    assertThat(snapshot.events()).containsExactly(buy);
  }

  @Test
  void givenLongPosition_whenSellApplied_thenQuantityDecreases() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent buy = event(10, BUY, 100);
    TradeEvent sell = event(11, SELL, 50);
    position.apply(buy);

    // when
    position.apply(sell);

    // then
    PositionSnapshot snapshot = position.snapshot();
    assertThat(snapshot.quantity()).isEqualTo(50);
    assertThat(snapshot.events()).containsExactly(buy, sell);
  }

  @Test
  void givenEmptyPosition_whenSellApplied_thenQuantityIsNegative() {
    // given
    Position position = new Position(ACC1_SEC1);

    // when
    position.apply(event(1, SELL, 30));

    // then
    assertThat(position.snapshot().quantity()).isEqualTo(-30);
  }

  @Test
  void givenCancelEvent_whenApplied_thenThrowsAndPositionUnchanged() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent buy = event(1, BUY, 100);
    position.apply(buy);

    // when / then
    assertThatThrownBy(() -> position.apply(event(1, CANCEL, 0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Use cancel(original) to apply a cancel");
    assertThat(position.snapshot()).isEqualTo(new PositionSnapshot(ACC1_SEC1, 100, List.of(buy)));
  }

  @Test
  void givenTradeForAnotherPosition_whenApplied_thenThrowsAndPositionUnchanged() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent otherPositionTrade = new TradeEvent(5, BUY, "ACC2", "SECXYZ", 33);

    // when / then
    assertThatThrownBy(() -> position.apply(otherPositionTrade))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("belongs to");
    assertThat(position.snapshot()).isEqualTo(new PositionSnapshot(ACC1_SEC1, 0, List.of()));
  }

  @Test
  void givenNullTrade_whenApplied_thenThrowsNullPointer() {
    // given
    Position position = new Position(ACC1_SEC1);

    // when / then
    assertThatThrownBy(() -> position.apply(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("trade must not be null");
  }

  @Test
  void givenBuy_whenCancelled_thenQuantityReversedAndCancelRecordedAfterOriginal() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent buy = event(21, BUY, 100);
    position.apply(buy);

    // when
    position.cancel(buy);

    // then
    PositionSnapshot snapshot = position.snapshot();
    assertThat(snapshot.quantity()).isZero();
    assertThat(snapshot.events()).containsExactly(buy, event(21, CANCEL, 0));
  }

  @Test
  void givenSell_whenCancelled_thenQuantityAddedBack() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent sell = event(11, SELL, 50);
    position.apply(event(10, BUY, 100));
    position.apply(sell);

    // when
    position.cancel(sell);

    // then
    assertThat(position.snapshot().quantity()).isEqualTo(100);
  }

  @Test
  void givenSeveralTrades_whenOneCancelled_thenOnlyThatTradeIsReversed() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent first = event(1, BUY, 100);
    TradeEvent second = event(2, SELL, 30);
    TradeEvent third = event(3, BUY, 5);
    position.apply(first);
    position.apply(second);
    position.apply(third);

    // when
    position.cancel(second);

    // then
    PositionSnapshot snapshot = position.snapshot();
    assertThat(snapshot.quantity()).isEqualTo(105);
    assertThat(snapshot.events()).containsExactly(first, second, third, event(2, CANCEL, 0));
  }

  @Test
  void givenTradeForAnotherPosition_whenCancelled_thenThrowsAndPositionUnchanged() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent buy = event(1, BUY, 100);
    position.apply(buy);
    TradeEvent otherPositionTrade = new TradeEvent(5, BUY, "ACC2", "SECXYZ", 33);

    // when / then
    assertThatThrownBy(() -> position.cancel(otherPositionTrade))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("belongs to");
    assertThat(position.snapshot()).isEqualTo(new PositionSnapshot(ACC1_SEC1, 100, List.of(buy)));
  }

  @Test
  void givenCancelEvent_whenCancelled_thenThrowsAndPositionUnchanged() {
    // given
    Position position = new Position(ACC1_SEC1);
    TradeEvent buy = event(21, BUY, 100);
    position.apply(buy);

    // when / then
    assertThatThrownBy(() -> position.cancel(event(21, CANCEL, 0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A cancel event cannot itself be cancelled");
    assertThat(position.snapshot()).isEqualTo(new PositionSnapshot(ACC1_SEC1, 100, List.of(buy)));
  }

  @Test
  void givenNullOriginal_whenCancelled_thenThrowsNullPointer() {
    // given
    Position position = new Position(ACC1_SEC1);

    // when / then
    assertThatThrownBy(() -> position.cancel(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("original must not be null");
  }

  /** Even-numbered trades are buys of 3, odd-numbered trades are sells of 1. */
  private static TradeEvent trade(int thread, int index) {
    long id = (long) thread * TRADES_PER_THREAD + index + 1;
    return index % 2 == 0 ? event(id, BUY, 3) : event(id, SELL, 1);
  }

  @Test
  @Timeout(30)
  void givenManyThreads_whenTradesAppliedConcurrently_thenNoUpdatesLost() throws Exception {
    // given
    Position position = new Position(ACC1_SEC1);
    CountDownLatch start = new CountDownLatch(1);
    List<Callable<Void>> writers = new ArrayList<>();
    for (int t = 0; t < THREADS; t++) {
      int thread = t;
      writers.add(
          () -> {
            start.await();
            for (int i = 0; i < TRADES_PER_THREAD; i++) {
              position.apply(trade(thread, i));
            }
            return null;
          });
    }

    // when
    runConcurrently(writers, start);

    // then
    long expectedQuantity = (long) THREADS * (TRADES_PER_THREAD / 2) * (3 - 1);
    PositionSnapshot snapshot = position.snapshot();
    assertThat(snapshot.quantity()).isEqualTo(expectedQuantity);
    assertThat(snapshot.events()).hasSize(THREADS * TRADES_PER_THREAD);
    assertThat(snapshot.events().stream().map(TradeEvent::id).distinct())
        .hasSize(THREADS * TRADES_PER_THREAD);
  }

  @Test
  @Timeout(30)
  void givenConcurrentWritersAndReaders_whenSnapshotsTaken_thenEverySnapshotIsConsistent()
      throws Exception {
    // given
    Position position = new Position(ACC1_SEC1);
    CountDownLatch start = new CountDownLatch(1);
    AtomicBoolean writing = new AtomicBoolean(true);
    List<Callable<Void>> writers = new ArrayList<>();
    for (int t = 0; t < THREADS / 2; t++) {
      int thread = t;
      writers.add(
          () -> {
            start.await();
            for (int i = 0; i < TRADES_PER_THREAD / 10; i++) {
              position.apply(trade(thread, i));
            }
            return null;
          });
    }
    List<Callable<Void>> readers = new ArrayList<>();
    List<String> inconsistencies = Collections.synchronizedList(new ArrayList<>());
    for (int r = 0; r < THREADS / 2; r++) {
      readers.add(
          () -> {
            start.await();
            while (writing.get()) {
              PositionSnapshot snapshot = position.snapshot();
              long netOfEvents =
                  snapshot.events().stream().mapToLong(TradeEvent::signedQuantity).sum();
              if (snapshot.quantity() != netOfEvents) {
                inconsistencies.add(
                    "quantity " + snapshot.quantity() + " but events net to " + netOfEvents);
              }
            }
            return null;
          });
    }

    // when
    ExecutorService executor = Executors.newFixedThreadPool(THREADS);
    try {
      List<Future<Void>> readerResults = readers.stream().map(executor::submit).toList();
      List<Future<Void>> writerResults = writers.stream().map(executor::submit).toList();
      start.countDown();
      for (Future<Void> result : writerResults) {
        result.get();
      }
      writing.set(false);
      for (Future<Void> result : readerResults) {
        result.get();
      }
    } finally {
      executor.shutdownNow();
    }

    // then
    assertThat(inconsistencies).isEmpty();
    assertThat(position.snapshot().events()).hasSize((THREADS / 2) * (TRADES_PER_THREAD / 10));
  }

  private void runConcurrently(List<Callable<Void>> tasks, CountDownLatch start)
      throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
    try {
      List<Future<Void>> results = tasks.stream().map(executor::submit).toList();
      start.countDown();
      for (Future<Void> result : results) {
        result.get();
      }
    } finally {
      executor.shutdownNow();
      executor.awaitTermination(5, TimeUnit.SECONDS);
    }
  }
}
