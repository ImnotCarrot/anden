package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.live.Departure;
import dev.anden.live.TripService;
import dev.anden.live.TripView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Viajes y salidas", description = "Recorrido de un tren y panel de salidas")
class TripController {

  private final TripService trips;
  private final ScheduleCatalog catalog;
  private final Clock clock;

  TripController(TripService trips, ScheduleCatalog catalog, Clock clock) {
    this.trips = trips;
    this.catalog = catalog;
    this.clock = clock;
  }

  @GetMapping("/trips/{id}")
  @Operation(
      summary = "Recorrido de un tren con la hora prevista y el retraso en cada parada",
      description =
          "Renfe solo predice la próxima parada de cada tren: ese retraso se aplica a las"
              + " siguientes. Las paradas ya pasadas no llevan retraso.")
  TripResponse trip(
      @Parameter(description = "trip_id de Renfe", example = "1040L19799C1") @PathVariable
          String id) {
    return trips
        .trip(id)
        .map(TripResponse::from)
        .orElseThrow(() ->
            new NotFoundException(
                "Viaje desconocido",
                "No hay ningún viaje " + id + " en los horarios de ayer, hoy y mañana."));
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
        trips.departures(id, limit).stream().map(DepartureResponse::from).toList());
  }

  /**
   * @param realtime true if Renfe reports a delay or cancellation for this trip right now
   * @param vehicle null if the train is not running now
   */
  record TripResponse(
      String tripId,
      LocalDate serviceDate,
      String nucleo,
      LineResponse line,
      String destination,
      boolean canceled,
      boolean realtime,
      VehicleResponse vehicle,
      List<StopResponse> stops) {

    static TripResponse from(TripView t) {
      return new TripResponse(
          t.tripId(),
          t.serviceDate(),
          t.nucleoId(),
          LineResponse.of(t.routeId(), t.line(), t.color(), t.textColor()),
          t.destination(),
          t.canceled(),
          t.realtime(),
          VehicleResponse.of(t.vehicle()),
          t.stops().stream().map(StopResponse::from).toList());
    }
  }

  /**
   * @param delay seconds; null if unknown or already passed
   * @param passed the train has already left this stop
   */
  record StopResponse(
      int sequence,
      String id,
      String name,
      Instant arrivalAt,
      Instant departureAt,
      Integer delay,
      Instant expectedArrival,
      Instant expectedDeparture,
      boolean passed) {

    static StopResponse from(TripView.Stop s) {
      return new StopResponse(
          s.sequence(),
          s.stopId(),
          s.name(),
          s.arrivalAt(),
          s.departureAt(),
          s.delaySeconds(),
          s.expectedArrival(),
          s.expectedDeparture(),
          s.passed());
    }
  }

  record StopRef(String id, String name) {}

  /**
   * @param generatedAt when the board was computed
   */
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
