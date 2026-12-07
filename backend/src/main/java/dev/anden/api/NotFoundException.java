package dev.anden.api;

/** A resource in the path that does not exist (answered with 404). */
final class NotFoundException extends RuntimeException {

  private final String title;

  NotFoundException(String title, String detail) {
    super(detail);
    this.title = title;
  }

  String title() {
    return title;
  }
}
