package dev.anden.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.Nucleo;
import dev.anden.punctuality.PunctualityReport;
import dev.anden.punctuality.PunctualityReport.DayStats;
import dev.anden.punctuality.PunctualityReport.HourStats;
import dev.anden.punctuality.PunctualityReport.LineStats;
import dev.anden.punctuality.PunctualityReport.Period;
import dev.anden.punctuality.PunctualityReport.Report;
import dev.anden.punctuality.PunctualityReport.Stats;
import dev.anden.punctuality.PunctualityReport.StopStats;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(PunctualityController.class)
@Import(PunctualityControllerTest.FixedClock.class)
class PunctualityControllerTest {

  /** 00:30 on 11 December in Madrid, still the 10th in UTC: yesterday is the 10th. */
  static final Instant NOW = Instant.parse("2026-12-10T23:30:00Z");

  static final LocalDate DAY = LocalDate.of(2026, 12, 10);

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClock {
    @Bean
    Clock clock() {
      return Clock.fixed(NOW, ZoneId.of("Europe/Madrid"));
    }
  }

  @Autowired MockMvcTester mvc;
  @MockitoBean PunctualityReport report;
  @MockitoBean ScheduleCatalog catalog;

  static final Stats EMPTY = new Stats(null, 0, 0, 0, 0, 0, null);

  @BeforeEach
  void knownNucleos() {
    given(catalog.nucleo("10")).willReturn(Optional.of(new Nucleo("10", "Madrid", 39, 95)));
    given(catalog.nucleo("99")).willReturn(Optional.empty());
    given(report.available()).willReturn(Optional.empty());
    given(report.report(any(), any(), any()))
        .willReturn(new Report(0, EMPTY, List.of(), List.of(), List.of(), List.of()));
  }

  @Test
  void mapsTheReportToItsPublicShape() {
    Stats c5 = new Stats(40L, 3, 1, 1, 1, 500, 400);
    given(report.available()).willReturn(Optional.of(new Period(DAY.minusDays(3), DAY)));
    given(report.report("10", DAY.minusDays(1), DAY))
        .willReturn(
            new Report(
                2,
                c5,
                List.of(new LineStats("10", "C5", "feca0a", "000000", c5)),
                List.of(new StopStats("18000", "Madrid-Atocha Cercanías", c5)),
                List.of(new HourStats(4, 7, c5)),
                List.of(new DayStats(DAY, c5))));

    assertThat(mvc.get().uri("/api/punctuality?nucleo=10&from=2026-12-09&to=2026-12-10"))
        .hasStatusOk()
        .bodyJson()
        .isStrictlyEqualTo(
            """
            {
              "nucleo": "10", "from": "2026-12-09", "to": "2026-12-10", "aggregatedDays": 2,
              "available": {"first": "2026-12-07", "last": "2026-12-10"},
              "summary": {"scheduled": 40, "observed": 3, "onTime": 1, "late": 1, "veryLate": 1,
                          "meanDelay": 167, "maxDelay": 400},
              "lines": [{"nucleo": "10", "name": "C5", "color": "#FECA0A", "textColor": "#000000",
                         "stats": {"scheduled": 40, "observed": 3, "onTime": 1, "late": 1,
                                   "veryLate": 1, "meanDelay": 167, "maxDelay": 400}}],
              "stops": [{"id": "18000", "name": "Madrid-Atocha Cercanías",
                         "stats": {"scheduled": 40, "observed": 3, "onTime": 1, "late": 1,
                                   "veryLate": 1, "meanDelay": 167, "maxDelay": 400}}],
              "hours": [{"weekday": 4, "hour": 7,
                         "stats": {"scheduled": 40, "observed": 3, "onTime": 1, "late": 1,
                                   "veryLate": 1, "meanDelay": 167, "maxDelay": 400}}],
              "days": [{"date": "2026-12-10",
                        "stats": {"scheduled": 40, "observed": 3, "onTime": 1, "late": 1,
                                  "veryLate": 1, "meanDelay": 167, "maxDelay": 400}}]
            }
            """);
  }

  @Test
  void byDefaultCoversTheLast30DaysUpToYesterdayInMadrid() {
    assertThat(mvc.get().uri("/api/punctuality?nucleo=10"))
        .hasStatusOk()
        .bodyJson()
        .isLenientlyEqualTo(
            """
            {"from": "2026-11-11", "to": "2026-12-10", "aggregatedDays": 0, "available": null,
             "summary": {"scheduled": null, "observed": 0, "meanDelay": null}}
            """);
    verify(report).report("10", LocalDate.of(2026, 11, 11), DAY);
  }

  @Test
  void aRangeEndingOnADayStartsThirtyDaysBefore() {
    assertThat(mvc.get().uri("/api/punctuality?to=2026-12-01")).hasStatusOk();

    verify(report).report(null, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 1));
  }

  @Test
  void daysCountBackFromYesterday() {
    assertThat(mvc.get().uri("/api/punctuality?nucleo=10&days=7")).hasStatusOk();

    verify(report).report("10", LocalDate.of(2026, 12, 4), DAY);
  }

  @Test
  void rejectsRangesThatMakeNoSense() {
    assertThat(mvc.get().uri("/api/punctuality?from=2026-12-01&days=7"))
        .hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(mvc.get().uri("/api/punctuality?days=0")).hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(mvc.get().uri("/api/punctuality?days=367")).hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(mvc.get().uri("/api/punctuality?from=2026-12-10&to=2026-12-09"))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("Rango de fechas no válido");
    assertThat(mvc.get().uri("/api/punctuality?from=2025-12-09&to=2026-12-10"))
        .hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(mvc.get().uri("/api/punctuality?from=2025-12-10&to=2026-12-10")).hasStatusOk();
    assertThat(mvc.get().uri("/api/punctuality?from=ayer")).hasStatus(HttpStatus.BAD_REQUEST);
  }

  @Test
  void rejectsUnknownNucleos() {
    assertThat(mvc.get().uri("/api/punctuality?nucleo=99")).hasStatus(HttpStatus.NOT_FOUND);
    assertThat(mvc.get().uri("/api/punctuality?nucleo=madrid")).hasStatus(HttpStatus.BAD_REQUEST);
  }
}
