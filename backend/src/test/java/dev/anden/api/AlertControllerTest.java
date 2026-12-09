package dev.anden.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import dev.anden.alerts.ActiveAlert;
import dev.anden.alerts.AlertBoard;
import dev.anden.alerts.AlertService;
import dev.anden.gtfs.realtime.ServiceAlert.ActivePeriod;
import dev.anden.gtfs.statics.ScheduleCatalog;
import java.time.Clock;
import java.time.Instant;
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

@WebMvcTest(AlertController.class)
@Import(AlertControllerTest.FixedClock.class)
class AlertControllerTest {

  static final Instant NOW = Instant.parse("2026-12-09T10:46:30Z");
  static final Instant FEED_AT = Instant.parse("2026-12-09T10:46:30Z");
  static final Instant SINCE = Instant.parse("2026-12-09T08:53:00Z");

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClock {
    @Bean
    Clock clock() {
      return Clock.fixed(NOW, ZoneId.of("Europe/Madrid"));
    }
  }

  @Autowired MockMvcTester mvc;
  @MockitoBean AlertService alerts;
  @MockitoBean ScheduleCatalog catalog;

  static ActiveAlert c5() {
    return new ActiveAlert(
        "AVISO_531528",
        List.of(new ActivePeriod(SINCE, null)),
        null,
        "MODIFIED_SERVICE",
        null,
        "#MadC5 Debido a una avería en la infraestructura…",
        List.of("10"),
        List.of(
            new ActiveAlert.Line("10", "C5", "feca0a", "000000", List.of("10T0017C5", "10T0018C5")),
            new ActiveAlert.Line("10", "C10", null, null, List.of("10T0002C10"))),
        List.of(new ActiveAlert.Stop("18003", "Méndez Álvaro", List.of("10"))));
  }

  @Test
  void listsActiveAlerts() {
    given(alerts.current()).willReturn(new AlertBoard(FEED_AT, List.of(c5())));
    given(alerts.active(NOW, null, null, null)).willReturn(List.of(c5()));

    assertThat(mvc.get().uri("/api/alerts"))
        .hasStatusOk()
        .bodyJson()
        .isLenientlyEqualTo(
            """
            {
              "feedTimestamp": "2026-12-09T10:46:30Z",
              "alerts": [{
                "id": "AVISO_531528",
                "activeSince": "2026-12-09T08:53:00Z",
                "activeUntil": null,
                "cause": null,
                "effect": "modified_service",
                "header": null,
                "description": "#MadC5 Debido a una avería en la infraestructura…",
                "nucleos": ["10"],
                "lines": [
                  {"nucleo": "10", "name": "C5", "color": "#FECA0A", "textColor": "#000000",
                   "routeIds": ["10T0017C5", "10T0018C5"]},
                  {"nucleo": "10", "name": "C10", "color": null, "textColor": null,
                   "routeIds": ["10T0002C10"]}
                ],
                "stops": [{"id": "18003", "name": "Méndez Álvaro", "nucleos": ["10"]}]
              }]
            }
            """);
  }

  @Test
  void passesTheFiltersOn() {
    given(alerts.current()).willReturn(new AlertBoard(FEED_AT, List.of(c5())));
    given(catalog.nucleo("10"))
        .willReturn(Optional.of(new ScheduleCatalog.Nucleo("10", "Madrid", 1, 1)));
    given(catalog.stop("18003"))
        .willReturn(
            Optional.of(
                new ScheduleCatalog.Stop("18003", "Méndez Álvaro", 40.3, -3.6, 1, List.of("10"))));
    given(catalog.routes(null))
        .willReturn(
            List.of(
                new ScheduleCatalog.Route("10T0017C5", "10", "C5", "x", 2, "FECA0A", "000000")));
    given(alerts.active(NOW, "10", "18003", "10T0017C5")).willReturn(List.of(c5()));

    assertThat(mvc.get().uri("/api/alerts?nucleo=10&stop=18003&route=10T0017C5"))
        .hasStatusOk()
        .bodyJson()
        .extractingPath("$.alerts[0].id")
        .isEqualTo("AVISO_531528");
  }

  @Test
  void isEmptyBeforeTheFirstRead() {
    given(alerts.current()).willReturn(new AlertBoard(null, List.of()));

    assertThat(mvc.get().uri("/api/alerts"))
        .hasStatusOk()
        .bodyJson()
        .isLenientlyEqualTo("{\"feedTimestamp\": null, \"alerts\": []}");
  }

  @Test
  void rejectsUnknownOrMalformedFilters() {
    given(alerts.current()).willReturn(new AlertBoard(FEED_AT, List.of()));
    given(catalog.nucleo(any())).willReturn(Optional.empty());
    given(catalog.stop(any())).willReturn(Optional.empty());
    given(catalog.routes(null)).willReturn(List.of());

    assertThat(mvc.get().uri("/api/alerts?nucleo=Madrid")).hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(mvc.get().uri("/api/alerts?nucleo=99")).hasStatus(HttpStatus.NOT_FOUND);
    assertThat(mvc.get().uri("/api/alerts?stop=99999"))
        .hasStatus(HttpStatus.NOT_FOUND)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("Estación desconocida");
    assertThat(mvc.get().uri("/api/alerts?route=10T9999C9"))
        .hasStatus(HttpStatus.NOT_FOUND)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("Línea desconocida");
  }
}
