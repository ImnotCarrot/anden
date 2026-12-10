package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.punctuality.PunctualityReport;
import dev.anden.punctuality.PunctualityReport.Period;
import dev.anden.punctuality.PunctualityReport.Report;
import dev.anden.punctuality.PunctualityReport.Stats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/punctuality")
@Tag(
    name = "Puntualidad",
    description =
        "Histórico propio de puntualidad, elaborado por anden a partir de los datos de Renfe")
class PunctualityController {

  /** Days shown when the range is not given, ending yesterday. */
  static final int DEFAULT_DAYS = 30;

  /** Longest range accepted, in days. */
  static final int MAX_DAYS = 366;

  private final PunctualityReport report;
  private final ScheduleCatalog catalog;
  private final Clock clock;

  /**
   * @param clock in Madrid time (see {@code TimeConfig}), which decides what "yesterday" is
   */
  PunctualityController(PunctualityReport report, ScheduleCatalog catalog, Clock clock) {
    this.report = report;
    this.catalog = catalog;
    this.clock = clock;
  }

  @GetMapping
  @Operation(
      summary =
          "Puntualidad de un núcleo por línea, estación, día de la semana y hora, y día a día",
      description =
          "Solo cuenta los días ya agregados (cada noche se agrega el anterior), así que hoy no"
              + " aparece. Cuenta las salidas que anden ha visto en tiempo real frente a las"
              + " previstas, y su retraso: en hora (menos de 1 min, adelantos incluidos), de 1 a 5"
              + " min y de 5 min o más. El rango se da con `from` y `to`, o con `days` (los"
              + " últimos días hasta `to`). Por defecto, los últimos 30 días hasta ayer.")
  PunctualityResponse punctuality(
      @Parameter(description = "Prefijo del núcleo, p. ej. 10 (Madrid)", example = "10")
          @RequestParam(required = false)
          @Pattern(regexp = UnknownNucleoException.PATTERN)
          String nucleo,
      @Parameter(description = "Primer día (fecha de servicio); no se combina con `days`")
          @RequestParam(required = false)
          LocalDate from,
      @Parameter(description = "Último día (fecha de servicio); por defecto, ayer")
          @RequestParam(required = false)
          LocalDate to,
      @Parameter(description = "Número de días hasta `to`, si no se da `from`; por defecto, 30")
          @RequestParam(required = false)
          @Min(1)
          @Max(MAX_DAYS)
          Integer days) {
    UnknownNucleoException.requireKnown(catalog, nucleo);
    if (from != null && days != null) {
      throw new BadRequestException(
          "Rango de fechas no válido", "Indica `from` o `days`, pero no los dos.");
    }
    // Yesterday by the server's clock, which is in Madrid time: the browser's may not match.
    LocalDate last = to != null ? to : LocalDate.now(clock).minusDays(1);
    LocalDate first =
        from != null ? from : last.minusDays((days != null ? days : DEFAULT_DAYS) - 1L);
    if (first.isAfter(last)) {
      throw new BadRequestException(
          "Rango de fechas no válido",
          "`from` (" + first + ") es posterior a `to` (" + last + ").");
    }
    if (ChronoUnit.DAYS.between(first, last) >= MAX_DAYS) {
      throw new BadRequestException(
          "Rango de fechas demasiado largo",
          "El rango puede tener " + MAX_DAYS + " días como mucho.");
    }
    return PunctualityResponse.from(
        nucleo, first, last, report.available().orElse(null), report.report(nucleo, first, last));
  }

  /**
   * @param from first service date of the range
   * @param to last service date of the range
   * @param aggregatedDays days of the range with data; 0 if none has been aggregated yet
   * @param available first and last day aggregated, of any núcleo; null if none yet
   * @param lines in the order of the schedule, not ranked
   * @param stops by name, not ranked
   * @param hours only the weekday and hour pairs with departures
   * @param days every aggregated day of the range, also those without departures of the núcleo
   */
  record PunctualityResponse(
      String nucleo,
      LocalDate from,
      LocalDate to,
      int aggregatedDays,
      Period available,
      StatsResponse summary,
      List<LineStatsResponse> lines,
      List<StopStatsResponse> stops,
      List<HourStatsResponse> hours,
      List<DayStatsResponse> days) {

    static PunctualityResponse from(
        String nucleo, LocalDate from, LocalDate to, Period available, Report r) {
      return new PunctualityResponse(
          nucleo,
          from,
          to,
          r.aggregatedDays(),
          available,
          StatsResponse.from(r.summary()),
          r.lines().stream()
              .map(l ->
                  new LineStatsResponse(
                      l.nucleoId(),
                      l.line(),
                      LineResponse.hex(l.color()),
                      LineResponse.hex(l.textColor()),
                      StatsResponse.from(l.stats())))
              .toList(),
          r.stops().stream()
              .map(s -> new StopStatsResponse(s.stopId(), s.name(), StatsResponse.from(s.stats())))
              .toList(),
          r.hours().stream()
              .map(h -> new HourStatsResponse(h.weekday(), h.hour(), StatsResponse.from(h.stats())))
              .toList(),
          r.days().stream()
              .map(d -> new DayStatsResponse(d.date(), StatsResponse.from(d.stats())))
              .toList());
    }
  }

  /**
   * Departures of a group.
   *
   * @param scheduled departures in the schedule; null if it was not loaded on those days
   * @param observed departures seen in realtime, split into onTime (under 1 min, early included),
   *     late (1 to 5 min) and veryLate (5 min or more)
   * @param meanDelay mean delay of the departures seen, in seconds; null if none was seen
   * @param maxDelay largest delay seen, in seconds; null if none was seen
   */
  record StatsResponse(
      Long scheduled,
      long observed,
      long onTime,
      long late,
      long veryLate,
      Long meanDelay,
      Integer maxDelay) {

    static StatsResponse from(Stats s) {
      Double mean = s.meanDelay();
      return new StatsResponse(
          s.scheduled(),
          s.observed(),
          s.onTime(),
          s.late(),
          s.veryLate(),
          mean == null ? null : Math.round(mean),
          s.maxDelay());
    }
  }

  /**
   * @param name short name, e.g. "C1"
   * @param color CSS hex; null if the line is no longer in the schedule
   */
  record LineStatsResponse(
      String nucleo, String name, String color, String textColor, StatsResponse stats) {}

  /**
   * @param name null if the station is no longer in the schedule
   */
  record StopStatsResponse(String id, String name, StatsResponse stats) {}

  /**
   * @param weekday 1 (Monday) to 7 (Sunday), of the service date
   * @param hour hour of the scheduled departure (0-23), Madrid time
   */
  record HourStatsResponse(int weekday, int hour, StatsResponse stats) {}

  record DayStatsResponse(LocalDate date, StatsResponse stats) {}
}
