package dev.anden.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.live.Departure;
import dev.anden.live.DepartureService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(DepartureController.class)
@Import(DepartureControllerTest.FixedClock.class)
class DepartureControllerTest {

  static final Instant NOW = Instant.parse("2026-12-08T21:20:00Z");
  static final LocalDate DAY = LocalDate.of(2026, 12, 8);

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClock {
    @Bean
    Clock clock() {
      return Clock.fixed(NOW, ZoneId.of("Europe/Madrid"));
    }
  }

  @Autowired MockMvcTester mvc;
  @MockitoBean DepartureService departures;
  @MockitoBean ScheduleCatalog catalog;

  @Test
  void showsTheDeparturesBoardOfAStop() {
    given(catalog.stop("06006"))
        .willReturn(
            Optional.of(
                new ScheduleCatalog.Stop(
                    "06006", "Lorca-Sutullena", 37.67, -1.69, 1, List.of("41"))));
    given(departures.departures("06006", 5))
        .willReturn(
            List.of(
                new Departure(
                    "4141M84929C2",
                    DAY,
                    "41T0027C2",
                    "41",
                    "C2",
                    "E93CAC",
                    "FFFFFF",
                    "Águilas",
                    Instant.parse("2026-12-08T21:30:00Z"),
                    null,
                    Instant.parse("2026-12-08T21:30:00Z"),
                    true,
                    true)));

    assertThat(mvc.get().uri("/api/stops/06006/departures?limit=5"))
        .hasStatusOk()
        .bodyJson()
        .isLenientlyEqualTo(
            """
            {
              "stop": {"id": "06006", "name": "Lorca-Sutullena"},
              "generatedAt": "2026-12-08T21:20:00Z",
              "departures": [{
                "tripId": "4141M84929C2",
                "line": {"name": "C2", "color": "#E93CAC"},
                "destination": "Águilas",
                "scheduledAt": "2026-12-08T21:30:00Z",
                "delay": null,
                "canceled": true,
                "realtime": true
              }]
            }
            """);
  }

  @Test
  void validatesTheStopAndTheLimit() {
    given(catalog.stop("99999")).willReturn(Optional.empty());

    assertThat(mvc.get().uri("/api/stops/99999/departures"))
        .hasStatus(HttpStatus.NOT_FOUND)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("Estación desconocida");
    assertThat(mvc.get().uri("/api/stops/06006/departures?limit=0"))
        .hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(mvc.get().uri("/api/stops/06006/departures?limit=51"))
        .hasStatus(HttpStatus.BAD_REQUEST);
  }
}
