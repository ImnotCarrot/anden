package dev.anden.api;

import dev.anden.alerts.ActiveAlert;
import dev.anden.alerts.AlertService;
import dev.anden.gtfs.realtime.ServiceAlert.ActivePeriod;
import dev.anden.gtfs.statics.ScheduleCatalog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
@Tag(name = "Incidencias", description = "Avisos de Renfe vigentes por núcleo, estación o línea")
class AlertController {

  private final AlertService alerts;
  private final ScheduleCatalog catalog;
  private final Clock clock;

  AlertController(AlertService alerts, ScheduleCatalog catalog, Clock clock) {
    this.alerts = alerts;
    this.catalog = catalog;
    this.clock = clock;
  }

  @GetMapping
  @Operation(
      summary = "Incidencias vigentes, de la más reciente a la más antigua",
      description =
          "El texto es el que publica Renfe, sin cambios. Con `stop` se incluyen también los avisos"
              + " de las líneas que paran en la estación. Los filtros se combinan.")
  AlertsResponse list(
      @Parameter(description = "Prefijo del núcleo, p. ej. 10 (Madrid)", example = "10")
          @RequestParam(required = false)
          @Pattern(regexp = UnknownNucleoException.PATTERN)
          String nucleo,
      @Parameter(description = "stop_id de Renfe", example = "18000")
          @RequestParam(required = false)
          String stop,
      @Parameter(description = "route_id de Renfe", example = "10T0017C5")
          @RequestParam(required = false)
          String route) {
    UnknownNucleoException.requireKnown(catalog, nucleo);
    if (stop != null && catalog.stop(stop).isEmpty()) {
      throw new NotFoundException(
          "Estación desconocida",
          "No hay ninguna estación " + stop + " con servicio. Consulta /api/stops.");
    }
    if (route != null && catalog.routes(null).stream().noneMatch(r -> r.id().equals(route))) {
      throw new NotFoundException(
          "Línea desconocida", "No hay ninguna ruta " + route + ". Consulta /api/routes.");
    }
    Instant now = clock.instant();
    return new AlertsResponse(
        alerts.current().feedTimestamp(),
        alerts.active(now, nucleo, stop, route).stream()
            .map(a -> AlertResponse.from(a, now))
            .toList());
  }

  /**
   * @param feedTimestamp when Renfe produced the notices; null before the first read
   */
  record AlertsResponse(Instant feedTimestamp, List<AlertResponse> alerts) {}

  /**
   * @param activeSince start of the current period; null if open-ended or unknown
   * @param activeUntil end of the current period; null if Renfe gives none (the usual case)
   * @param cause GTFS-RT cause in lower case, e.g. "maintenance"; null if not given
   * @param effect GTFS-RT effect in lower case, e.g. "modified_service"; null if not given
   * @param header short text; null if not given (Renfe only fills the description)
   */
  record AlertResponse(
      String id,
      Instant activeSince,
      Instant activeUntil,
      String cause,
      String effect,
      String header,
      String description,
      List<String> nucleos,
      List<AlertLineResponse> lines,
      List<AlertStopResponse> stops) {

    static AlertResponse from(ActiveAlert a, Instant now) {
      ActivePeriod period = a.periodAt(now);
      return new AlertResponse(
          a.id(),
          period != null ? period.start() : null,
          period != null ? period.end() : null,
          lower(a.cause()),
          lower(a.effect()),
          a.header(),
          a.description(),
          a.nucleoIds(),
          a.lines().stream().map(AlertLineResponse::from).toList(),
          a.stops().stream().map(AlertStopResponse::from).toList());
    }

    private static String lower(String value) {
      return value == null ? null : value.toLowerCase(Locale.ROOT);
    }
  }

  /**
   * A line affected by the notice, with every route variant the notice names.
   *
   * @param color null if the route is not in the current schedule
   */
  record AlertLineResponse(
      String nucleo, String name, String color, String textColor, List<String> routeIds) {

    static AlertLineResponse from(ActiveAlert.Line l) {
      return new AlertLineResponse(
          l.nucleoId(),
          l.name(),
          LineResponse.hex(l.color()),
          LineResponse.hex(l.textColor()),
          l.routeIds());
    }
  }

  /**
   * @param name null if the stop has no service in the current schedule
   */
  record AlertStopResponse(String id, String name, List<String> nucleos) {

    static AlertStopResponse from(ActiveAlert.Stop s) {
      return new AlertStopResponse(s.id(), s.name(), s.nucleoIds());
    }
  }
}
