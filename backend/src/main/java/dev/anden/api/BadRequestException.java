package dev.anden.api;

/** Parameters that are well formed one by one but make no sense together (answered with 400). */
final class BadRequestException extends RuntimeException {

  private final String title;

  BadRequestException(String title, String detail) {
    super(detail);
    this.title = title;
  }

  String title() {
    return title;
  }
}
