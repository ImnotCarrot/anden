package dev.anden.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.Nucleo;
import dev.anden.gtfs.statics.ScheduleCatalog.Route;
import dev.anden.gtfs.statics.ScheduleCatalog.Stop;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(NetworkController.class)
class NetworkControllerTest {

  private static final Nucleo MURCIA = new Nucleo("41", "Murcia/Alicante", 2, 21);

  @Autowired MockMvcTester mvc;
  @MockitoBean ScheduleCatalog catalog;

  @BeforeEach
  void knownNucleos() {
    given(catalog.nucleos()).willReturn(List.of(MURCIA));
    given(catalog.nucleo("41")).willReturn(Optional.of(MURCIA));
    given(catalog.nucleo("99")).willReturn(Optional.empty());
  }

  @Test
  void listsNucleos() {
    assertThat(mvc.get().uri("/api/nucleos"))
        .hasStatusOk()
        .bodyJson()
        .isLenientlyEqualTo(
            """
            [{"id": "41", "name": "Murcia/Alicante", "routes": 2, "stops": 21}]
            """);
  }

  @Test
  void mapsRoutesToTheirPublicShape() {
    given(catalog.routes("41"))
        .willReturn(
            List.of(
                new Route(
                    "41T0001C1",
                    "41",
                    "C1",
                    "Murcia del Carmen - Alacant Terminal",
                    2,
                    "73B6E0",
                    "FFFFFF"),
                new Route(
                    "41T0027C2",
                    "41",
                    "C2",
                    "Murcia del Carmen - Aguilas",
                    3,
                    "E93CAC",
                    "FFFFFF")));

    assertThat(mvc.get().uri("/api/routes?nucleo=41"))
        .hasStatusOk()
        .bodyJson()
        .isStrictlyEqualTo(
            """
            [
              {"id": "41T0001C1", "nucleo": "41", "shortName": "C1",
               "longName": "Murcia del Carmen - Alacant Terminal", "mode": "rail",
               "color": "#73B6E0", "textColor": "#FFFFFF"},
              {"id": "41T0027C2", "nucleo": "41", "shortName": "C2",
               "longName": "Murcia del Carmen - Aguilas", "mode": "bus",
               "color": "#E93CAC", "textColor": "#FFFFFF"}
            ]
            """);
  }

  @Test
  void mapsStopAccessibility() {
    given(catalog.stops("41"))
        .willReturn(
            List.of(
                new Stop("06100", "Alhama de Murcia", 37.85, -1.42, 1, List.of("41")),
                new Stop("07004", "Lorca-Sutullena", 37.67, -1.70, 2, List.of("41")),
                new Stop("61200", "Murcia del Carmen", 37.97, -1.13, null, List.of("41"))));

    var body = assertThat(mvc.get().uri("/api/stops?nucleo=41")).hasStatusOk().bodyJson();
    body.extractingPath("$[*].accessible").asArray().containsExactly(true, false, null);
    body.extractingPath("$[0].nucleos").asArray().containsExactly("41");
  }

  @Test
  void listsEveryNucleoWhenNoneIsGiven() {
    given(catalog.routes(null)).willReturn(List.of());

    assertThat(mvc.get().uri("/api/routes")).hasStatusOk().bodyJson().isEqualTo("[]");
  }

  @Test
  void unknownNucleoIsNotFound() {
    var result = mvc.get().uri("/api/stops?nucleo=99").exchange();

    assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Núcleo desconocido");
  }

  @Test
  void malformedNucleoIsABadRequest() {
    assertThat(mvc.get().uri("/api/routes?nucleo=madrid")).hasStatus(HttpStatus.BAD_REQUEST);
  }
}
