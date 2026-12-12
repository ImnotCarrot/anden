package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.live.Departure;
import dev.anden.live.DepartureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Salidas", description = "Panel de salidas de una estación")
class DepartureController {

  private final DepartureService service;
  private final ScheduleCatalog catalog;
  private final Clock clock;

  DepartureController(DepartureService service, ScheduleCatalog catalog, Clock clock) {
    this.service = service;
    this.catalog = catalog;
    this.clock = clock;
  }

  @GetMapping("/stops/{id}/departures")
  @Operation(
      summary = "Próximas salidas de una estación, ordenadas por la hora estimada",
      description = "Incluye los trenes cancelados cuya hora prevista no ha pasado.")
  DeparturesResponse departures(
      @Parameter(description = "stop_id de Renfe", example = "18000") @PathVariable String id,
      @Parameter(description = "Número máximo de salidas")
          @RequestParam(defaultValue = "10")
          @Min(1)
          @Max(50)
          int limit) {
    ScheduleCatalog.Stop stop =
        catalog
            .stop(id)
            .orElseThrow(() ->
                new NotFoundException(
                    "Estación desconocida",
                    "No hay ninguna estación " + id + " con servicio. Consulta /api/stops."));
    return new DeparturesResponse(
        new StopRef(stop.id(), stop.name()),
        clock.instant(),
        service.departures(id, limit).stream().map(DepartureResponse::from).toList());
  }

  record StopRef(String id, String name) {}

  record DeparturesResponse(
      StopRef stop, Instant generatedAt, List<DepartureResponse> departures) {}

  /**
   * @param delay seconds; null when Renfe reports nothing for the trip yet
   * @param expectedAt scheduledAt plus the delay
   * @param realtime true if the delay or the cancellation comes from the realtime feed
   */
  record DepartureResponse(
      String tripId,
      String nucleo,
      LineResponse line,
      String destination,
      Instant scheduledAt,
      Integer delay,
      Instant expectedAt,
      boolean canceled,
      boolean realtime) {

    static DepartureResponse from(Departure d) {
      return new DepartureResponse(
          d.tripId(),
          d.nucleoId(),
          LineResponse.of(d.routeId(), d.line(), d.color(), d.textColor()),
          d.destination(),
          d.scheduledAt(),
          d.delaySeconds(),
          d.expectedAt(),
          d.canceled(),
          d.realtime());
    }
  }
}
