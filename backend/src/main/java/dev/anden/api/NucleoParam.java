package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;

/** The optional {@code nucleo} parameter that several endpoints share. */
final class NucleoParam {

  /** Two digits, the prefix Renfe uses for each núcleo. */
  static final String PATTERN = "\\d{2}";

  private NucleoParam() {}

  /** Accepts null (no filter) and known núcleos; a well-formed unknown one is a 404. */
  static void requireKnown(ScheduleCatalog catalog, String nucleo) {
    if (nucleo != null && catalog.nucleo(nucleo).isEmpty()) {
      throw new NotFoundException(
          "Núcleo desconocido", "No existe el núcleo " + nucleo + ". Consulta /api/nucleos.");
    }
  }
}
