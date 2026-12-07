package dev.anden.api;

import dev.anden.gtfs.statics.ScheduleCatalog;

/** A {@code nucleo} parameter that is well formed but does not exist (answered with 404). */
final class UnknownNucleoException extends RuntimeException {

  /** Two digits, the prefix Renfe uses for each núcleo. */
  static final String PATTERN = "\\d{2}";

  UnknownNucleoException(String nucleo) {
    super("No existe el núcleo " + nucleo + ". Consulta /api/nucleos.");
  }

  /** Accepts null (no filter) and known núcleos. */
  static void requireKnown(ScheduleCatalog catalog, String nucleo) {
    if (nucleo != null && catalog.nucleo(nucleo).isEmpty()) {
      throw new UnknownNucleoException(nucleo);
    }
  }
}
