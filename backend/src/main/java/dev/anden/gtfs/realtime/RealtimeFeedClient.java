package dev.anden.gtfs.realtime;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import dev.anden.config.AndenProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Reads one GTFS-Realtime feed. Renfe answers {@code If-None-Match} with a 304 when the data has
 * not changed, which saves the ~30 KB body; {@code If-Modified-Since} is not honoured.
 */
@Component
class RealtimeFeedClient {

  private static final Pattern MAX_AGE = Pattern.compile("max-age=(\\d+)");

  private final RealtimeProperties properties;
  private final String userAgent;
  private final HttpClient http;

  RealtimeFeedClient(RealtimeProperties properties, AndenProperties anden) {
    this.properties = properties;
    this.userAgent = anden.userAgent();
    this.http =
        HttpClient.newBuilder()
            .connectTimeout(properties.timeout())
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
  }

  /**
   * @param etag validator of the data already held, or null to always download
   * @throws RealtimeFetchException on network errors or an unexpected status
   * @throws RealtimeFormatException if the body is not a GTFS-Realtime message
   */
  FetchResult fetch(FeedKind kind, String etag) {
    URI url = properties.url(kind);
    HttpRequest.Builder request =
        HttpRequest.newBuilder(url)
            .timeout(properties.timeout())
            .header("User-Agent", userAgent)
            .GET();
    if (etag != null) {
      request.header("If-None-Match", etag);
    }
    HttpResponse<byte[]> response;
    try {
      response = http.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    } catch (IOException e) {
      throw new RealtimeFetchException("Cannot read " + url + ": " + e, e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RealtimeFetchException("Interrupted while reading " + url, e);
    }

    Optional<Duration> maxAge = maxAge(response.headers());
    if (response.statusCode() == 304 && etag != null) {
      return new FetchResult.NotModified(maxAge);
    }
    if (response.statusCode() != 200) {
      throw new RealtimeFetchException("GET " + url + " returned HTTP " + response.statusCode());
    }
    try {
      FeedMessage message = FeedMessage.parseFrom(response.body());
      if (!message.hasHeader()) {
        throw new RealtimeFormatException(url + " has no GTFS-Realtime header", null);
      }
      return new FetchResult.Modified(
          message, response.headers().firstValue("ETag").orElse(null), maxAge);
    } catch (InvalidProtocolBufferException e) {
      throw new RealtimeFormatException(url + " is not a GTFS-Realtime message", e);
    }
  }

  /** {@code Cache-Control} may come as several headers ({@code max-age=30} and {@code public}). */
  private static Optional<Duration> maxAge(HttpHeaders headers) {
    for (String value : headers.allValues("Cache-Control")) {
      Matcher matcher = MAX_AGE.matcher(value);
      if (matcher.find()) {
        return Optional.of(Duration.ofSeconds(Long.parseLong(matcher.group(1))));
      }
    }
    return Optional.empty();
  }

  /** Outcome of a successful read. */
  sealed interface FetchResult {

    Optional<Duration> maxAge();

    /** New data, with the validator to send next time (null if the server gave none). */
    record Modified(FeedMessage message, String etag, Optional<Duration> maxAge)
        implements FetchResult {}

    /** The data held is still current. */
    record NotModified(Optional<Duration> maxAge) implements FetchResult {}
  }
}
