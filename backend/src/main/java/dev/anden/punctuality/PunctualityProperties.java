package dev.anden.punctuality;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under {@code anden.punctuality.*}.
 *
 * @param cron when the nightly aggregation runs (Europe/Madrid); "-" disables it
 * @param aggregateOnStartup catch up on days not aggregated yet when the application starts
 * @param retentionDays days of detail kept; older partitions are dropped once aggregated
 */
@ConfigurationProperties("anden.punctuality")
public record PunctualityProperties(
    @DefaultValue("0 30 4 * * *") String cron,
    @DefaultValue("true") boolean aggregateOnStartup,
    @DefaultValue("30") int retentionDays) {}
