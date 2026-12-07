package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.Nucleo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Red", description = "Núcleos de Cercanías, líneas y estaciones")
class NetworkController {

  private static final String NUCLEO_PATTERN = "\\d{2}";

  private final ScheduleCatalog catalog;

  NetworkController(ScheduleCatalog catalog) {
    this.catalog = catalog;
  }

  @GetMapping("/nucleos")
  @Operation(summary = "Núcleos de Cercanías, con su número de líneas y estaciones con servicio")
  List<NucleoResponse> nucleos() {
    return catalog.nucleos().stream().map(NucleoResponse::from).toList();
  }

  @GetMapping("/routes")
  @Operation(summary = "Líneas de un núcleo, o de todos si no se indica")
  List<RouteResponse> routes(
      @Parameter(description = "Prefijo del núcleo, p. ej. 41 (Murcia/Alicante)", example = "41")
          @RequestParam(required = false)
          @Pattern(regexp = NUCLEO_PATTERN)
          String nucleo) {
    requireKnown(nucleo);
    return catalog.routes(nucleo).stream().map(RouteResponse::from).toList();
  }

  @GetMapping("/stops")
  @Operation(summary = "Estaciones con servicio en un núcleo, o en todos si no se indica")
  List<StopResponse> stops(
      @Parameter(description = "Prefijo del núcleo, p. ej. 10 (Madrid)", example = "10")
          @RequestParam(required = false)
          @Pattern(regexp = NUCLEO_PATTERN)
          String nucleo) {
    requireKnown(nucleo);
    return catalog.stops(nucleo).stream().map(StopResponse::from).toList();
  }

  private void requireKnown(String nucleo) {
    if (nucleo != null && catalog.nucleo(nucleo).isEmpty()) {
      throw new UnknownNucleoException(nucleo);
    }
  }

  @ExceptionHandler(UnknownNucleoException.class)
  ProblemDetail unknownNucleo(UnknownNucleoException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    problem.setTitle("Núcleo desconocido");
    return problem;
  }

  static final class UnknownNucleoException extends RuntimeException {
    UnknownNucleoException(String nucleo) {
      super("No existe el núcleo " + nucleo + ". Consulta /api/nucleos.");
    }
  }

  record NucleoResponse(String id, String name, int routes, int stops) {
    static NucleoResponse from(Nucleo n) {
      return new NucleoResponse(n.id(), n.name(), n.routes(), n.stops());
    }
  }

  /**
   * @param mode "rail" or "bus" (replacement road services)
   * @param color line colour as CSS hex, e.g. "#73B6E0"
   */
  record RouteResponse(
      String id,
      String nucleo,
      String shortName,
      String longName,
      String mode,
      String color,
      String textColor) {
    static RouteResponse from(ScheduleCatalog.Route r) {
      return new RouteResponse(
          r.id(),
          r.nucleoId(),
          r.shortName(),
          r.longName(),
          r.type() == 3 ? "bus" : "rail",
          hex(r.color()),
          hex(r.textColor()));
    }

    private static String hex(String color) {
      return color == null ? null : "#" + color;
    }
  }

  /**
   * @param accessible true if wheelchair accessible, false if not, null if unknown
   */
  record StopResponse(
      String id, String name, double lat, double lon, Boolean accessible, List<String> nucleos) {
    static StopResponse from(ScheduleCatalog.Stop s) {
      Integer w = s.wheelchairBoarding();
      Boolean accessible = w == null || w == 0 ? null : w == 1;
      return new StopResponse(s.id(), s.name(), s.lat(), s.lon(), accessible, s.nucleos());
    }
  }
}
