package dev.anden.gtfs.statics;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds GTFS zips from the fixture directories under {@code src/test/resources/gtfs}. The fixtures
 * are kept unzipped so changes to them show up in diffs.
 */
final class GtfsFixtures {

  private GtfsFixtures() {}

  /**
   * {@code murcia-mini}: real rows cut from Renfe's feed of 2026-12-07 (padding included), núcleo
   * 41, trains 24700 (C1) and 84929 (C2, runs past midnight) on 2026-12-07..10. Train 24700 does
   * not run on the 8th.
   */
  static Path zip(String fixture, Path targetDir) {
    try {
      Path source = Path.of(GtfsFixtures.class.getResource("/gtfs/" + fixture).toURI());
      Path zip = targetDir.resolve(fixture + ".zip");
      try (OutputStream out = Files.newOutputStream(zip);
          ZipOutputStream zipOut = new ZipOutputStream(out);
          Stream<Path> files = Files.list(source)) {
        for (Path file : files.sorted().toList()) {
          zipOut.putNextEntry(new ZipEntry(file.getFileName().toString()));
          Files.copy(file, zipOut);
          zipOut.closeEntry();
        }
      }
      return zip;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
  }
}
