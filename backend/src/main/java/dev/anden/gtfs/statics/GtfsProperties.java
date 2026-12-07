package dev.anden.gtfs.statics;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under {@code anden.gtfs.*}.
 *
 * @param url GTFS zip published by Renfe Data
 * @param cacheDir where the last downloaded zip and its validators are kept
 * @param cron when the daily refresh runs (Europe/Madrid); "-" disables it
 * @param importOnStartup refresh in the background when the application starts
 * @param userAgent identifies anden to the data provider
 * @param timeout connect and request timeout for the download
 */
@ConfigurationProperties("anden.gtfs")
public record GtfsProperties(
    @DefaultValue("https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip") URI url,
    @DefaultValue("data/gtfs") Path cacheDir,
    @DefaultValue("0 0 5 * * *") String cron,
    @DefaultValue("true") boolean importOnStartup,
    @DefaultValue("anden/0.1 (+https://github.com/ImnotCarrot/anden)") String userAgent,
    @DefaultValue("2m") Duration timeout) {}
