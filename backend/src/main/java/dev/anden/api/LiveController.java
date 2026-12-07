package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.live.LiveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/live")
@Tag(name = "En vivo", description = "Trenes en circulación, actualizados cada 30 s")
class LiveController {

  private final LiveService live;
  private final LiveStreams streams;
  private final ScheduleCatalog catalog;

  LiveController(LiveService live, LiveStreams streams, ScheduleCatalog catalog) {
    this.live = live;
    this.streams = streams;
    this.catalog = catalog;
  }

  @GetMapping
  @Operation(summary = "Trenes en circulación ahora, de un núcleo o de toda España")
  LiveResponse now(
      @Parameter(description = "Prefijo del núcleo, p. ej. 10 (Madrid)", example = "10")
          @RequestParam(required = false)
          @Pattern(regexp = UnknownNucleoException.PATTERN)
          String nucleo) {
    UnknownNucleoException.requireKnown(catalog, nucleo);
    return LiveResponse.from(live.current(), nucleo);
  }

  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  @Operation(
      summary = "Flujo Server-Sent Events con los trenes en circulación",
      description =
          "Al conectar envía el estado actual y después un evento `snapshot` (mismo cuerpo que"
              + " `/api/live`) con cada nueva lectura del tiempo real.")
  SseEmitter stream(
      @Parameter(description = "Prefijo del núcleo, p. ej. 10 (Madrid)", example = "10")
          @RequestParam(required = false)
          @Pattern(regexp = UnknownNucleoException.PATTERN)
          String nucleo) {
    UnknownNucleoException.requireKnown(catalog, nucleo);
    return streams.subscribe(nucleo);
  }
}
