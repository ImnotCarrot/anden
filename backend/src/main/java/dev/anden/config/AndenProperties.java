package dev.anden.config;

import java.time.Instant;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Application settings under the {@code anden.*} prefix.
 *
 * @param zoneId zone of every service date and schedule time
 * @param startTime if set, the clock starts at this instant and runs normally from there. Lets the
 *     E2E tests replay recorded feeds against the schedule of the day they were recorded; leave it
 *     unset in production.
 * @param userAgent sent with every request to Renfe, so they know who is reading their feeds
 */
@ConfigurationProperties("anden")
public record AndenProperties(
    @DefaultValue("Europe/Madrid") ZoneId zoneId,
    Instant startTime,
    @DefaultValue("anden (+https://github.com/ImnotCarrot/anden)") String userAgent) {}
