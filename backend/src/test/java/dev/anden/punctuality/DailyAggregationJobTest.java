package dev.anden.punctuality;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class DailyAggregationJobTest {

  // 04:30 in Madrid on the 11th: the 10th is the day that has just finished.
  static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-11T03:30:00Z"), ZoneId.of("Europe/Madrid"));
  static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

  private final DailyAggregator aggregator = mock(DailyAggregator.class);
  private final DailyAggregationJob job =
      new DailyAggregationJob(aggregator, new PunctualityProperties("-", false, 30), CLOCK);

  @Test
  void aggregatesThePendingDaysThenDropsTheOldDetail() {
    LocalDate missed = TODAY.minusDays(3);
    LocalDate yesterday = TODAY.minusDays(1);
    given(aggregator.pending(TODAY)).willReturn(List.of(missed, yesterday));

    job.run();

    var order = org.mockito.Mockito.inOrder(aggregator);
    order.verify(aggregator).aggregate(missed);
    order.verify(aggregator).aggregate(yesterday);
    order.verify(aggregator).dropOlderThan(TODAY, 30);
  }

  @Test
  void aFailureKeepsTheDetailForTheNextRun() {
    given(aggregator.pending(TODAY)).willReturn(List.of(TODAY.minusDays(1)));
    given(aggregator.aggregate(TODAY.minusDays(1))).willThrow(new IllegalStateException("down"));

    job.run();

    then(aggregator).should(never()).dropOlderThan(TODAY, 30);
  }
}
