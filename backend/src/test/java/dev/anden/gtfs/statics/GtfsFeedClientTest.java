package dev.anden.gtfs.statics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.sun.net.httpserver.HttpServer;
import dev.anden.config.AndenProperties;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GtfsFeedClientTest {

  private static final String ETAG = "\"6b162338-f24c60\"";
  private static final String LAST_MODIFIED = "Mon, 07 Dec 2026 03:08:40 GMT";
  private static final byte[] BODY = "zip bytes".getBytes(StandardCharsets.UTF_8);

  @TempDir Path cacheDir;
  private HttpServer server;
  private final List<String> ifNoneMatch = new ArrayList<>();
  private final List<String> userAgents = new ArrayList<>();
  private final AtomicInteger status = new AtomicInteger(200);

  @BeforeEach
  void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    server.createContext(
        "/gtfs.zip",
        exchange -> {
          String validator = exchange.getRequestHeaders().getFirst("If-None-Match");
          ifNoneMatch.add(validator);
          userAgents.add(exchange.getRequestHeaders().getFirst("User-Agent"));
          if (ETAG.equals(validator)) {
            exchange.sendResponseHeaders(304, -1);
          } else if (status.get() != 200) {
            exchange.sendResponseHeaders(status.get(), -1);
          } else {
            exchange.getResponseHeaders().add("ETag", ETAG);
            exchange.getResponseHeaders().add("Last-Modified", LAST_MODIFIED);
            exchange.sendResponseHeaders(200, BODY.length);
            exchange.getResponseBody().write(BODY);
          }
          exchange.close();
        });
    server.start();
  }

  @AfterEach
  void stopServer() {
    server.stop(0);
  }

  private GtfsFeedClient client() {
    URI url = URI.create("http://localhost:" + server.getAddress().getPort() + "/gtfs.zip");
    return new GtfsFeedClient(
        new GtfsProperties(url, cacheDir, "-", false, Duration.ofSeconds(5)),
        new AndenProperties(ZoneId.of("Europe/Madrid"), null, "anden-test"));
  }

  @Test
  void downloadsAndRemembersValidators() throws IOException {
    GtfsFeed feed = client().fetch();

    assertThat(feed.downloaded()).isTrue();
    assertThat(Files.readAllBytes(feed.zip())).isEqualTo(BODY);
    assertThat(feed.etag()).isEqualTo(ETAG);
    assertThat(feed.lastModified()).isEqualTo(Instant.parse("2026-12-07T03:08:40Z"));
    assertThat(ifNoneMatch).containsExactly((String) null);
    assertThat(userAgents).containsExactly("anden-test");
  }

  @Test
  void reusesTheCachedCopyWhenNotModified() throws IOException {
    client().fetch();

    GtfsFeed second = client().fetch();

    assertThat(second.downloaded()).isFalse();
    assertThat(Files.readAllBytes(second.zip())).isEqualTo(BODY);
    assertThat(second.etag()).isEqualTo(ETAG);
    assertThat(ifNoneMatch).containsExactly(null, ETAG);
  }

  @Test
  void failsOnServerErrorsAndKeepsNoPartialFile() throws IOException {
    status.set(503);

    assertThatExceptionOfType(GtfsDownloadException.class)
        .isThrownBy(() -> client().fetch())
        .withMessageContaining("503");
    try (var files = Files.list(cacheDir)) {
      assertThat(files).isEmpty();
    }
  }
}
