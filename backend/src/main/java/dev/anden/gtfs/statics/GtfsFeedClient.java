package dev.anden.gtfs.statics;

import dev.anden.config.AndenProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Downloads the GTFS zip with a conditional request: the last zip and its ETag/Last-Modified are
 * kept in {@code cacheDir}, so an unchanged feed costs a 304 instead of 16 MB.
 */
@Component
class GtfsFeedClient {

  private static final Logger log = LoggerFactory.getLogger(GtfsFeedClient.class);
  private static final String ZIP = "gtfs.zip";
  private static final String META = "gtfs.properties";

  private final GtfsProperties properties;
  private final String userAgent;
  private final HttpClient http;

  GtfsFeedClient(GtfsProperties properties, AndenProperties anden) {
    this.properties = properties;
    this.userAgent = anden.userAgent();
    this.http =
        HttpClient.newBuilder()
            .connectTimeout(properties.timeout())
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
  }

  /** Returns the current feed, downloading it only if it changed since the cached copy. */
  GtfsFeed fetch() {
    Path dir = properties.cacheDir();
    Path zip = dir.resolve(ZIP);
    Path meta = dir.resolve(META);
    Properties cached = readMeta(meta);
    boolean haveCopy = Files.isRegularFile(zip) && !cached.isEmpty();

    HttpRequest.Builder request =
        HttpRequest.newBuilder(properties.url())
            .timeout(properties.timeout())
            .header("User-Agent", userAgent)
            .GET();
    if (haveCopy) {
      if (cached.getProperty("etag") != null) {
        request.header("If-None-Match", cached.getProperty("etag"));
      }
      if (cached.getProperty("last-modified") != null) {
        request.header("If-Modified-Since", cached.getProperty("last-modified"));
      }
    }

    try {
      Files.createDirectories(dir);
      HttpResponse<InputStream> response =
          http.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
      try (InputStream body = response.body()) {
        if (response.statusCode() == 304 && haveCopy) {
          log.info("GTFS feed not modified since {}", cached.getProperty("last-modified"));
          return feed(zip, cached, false);
        }
        if (response.statusCode() != 200) {
          throw new GtfsDownloadException(
              "GET " + properties.url() + " returned HTTP " + response.statusCode());
        }
        Path partial = Files.createTempFile(dir, "gtfs-", ".part");
        try {
          Files.copy(body, partial, StandardCopyOption.REPLACE_EXISTING);
          Files.move(partial, zip, StandardCopyOption.REPLACE_EXISTING);
        } finally {
          Files.deleteIfExists(partial);
        }
      }
      Properties fresh = new Properties();
      response.headers().firstValue("ETag").ifPresent(v -> fresh.setProperty("etag", v));
      response
          .headers()
          .firstValue("Last-Modified")
          .ifPresent(v -> fresh.setProperty("last-modified", v));
      writeMeta(meta, fresh);
      log.info("Downloaded GTFS feed ({} bytes, ETag {})", Files.size(zip), fresh.get("etag"));
      return feed(zip, fresh, true);
    } catch (IOException e) {
      throw new GtfsDownloadException("Cannot download " + properties.url(), e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new GtfsDownloadException("Interrupted while downloading " + properties.url(), e);
    }
  }

  private GtfsFeed feed(Path zip, Properties meta, boolean downloaded) {
    return new GtfsFeed(
        zip,
        properties.url().toString(),
        meta.getProperty("etag"),
        parseHttpDate(meta.getProperty("last-modified")),
        downloaded);
  }

  private static Instant parseHttpDate(String value) {
    if (value == null) {
      return null;
    }
    try {
      return ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
    } catch (DateTimeParseException e) {
      log.warn("Ignoring unparseable Last-Modified '{}'", value);
      return null;
    }
  }

  private static Properties readMeta(Path meta) {
    Properties props = new Properties();
    if (Files.isRegularFile(meta)) {
      try (InputStream in = Files.newInputStream(meta)) {
        props.load(in);
      } catch (IOException e) {
        log.warn("Ignoring unreadable {}", meta, e);
        props.clear();
      }
    }
    return props;
  }

  private static void writeMeta(Path meta, Properties props) {
    try (OutputStream out = Files.newOutputStream(meta)) {
      props.store(out, "Validators of the cached GTFS zip");
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write " + meta, e);
    }
  }
}
