package dev.anden.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Application settings under the {@code anden.*} prefix. */
@ConfigurationProperties("anden")
public record AndenProperties(@DefaultValue("Europe/Madrid") ZoneId zoneId) {}
