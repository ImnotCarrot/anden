package dev.anden.api;

/** A requested station, núcleo or line that does not exist (answered with 404). */
final class NotFoundException extends RuntimeException {

  private final String title;

  NotFoundException(String title, String detail) {
    super(detail);
    this.title = title;
  }

  static NotFoundException unknownStop(String id) {
    return new NotFoundException(
        "Estación desconocida",
        "No hay ninguna estación " + id + " con servicio. Consulta /api/stops.");
  }

  String title() {
    return title;
  }
}
