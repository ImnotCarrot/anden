package dev.anden.config;

import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Every date the application reasons about (service day, schedule window, punctuality) is a Madrid
 * date, regardless of the server's own time zone. Injecting a {@link Clock} keeps that explicit and
 * lets tests pin the time.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AndenProperties.class)
class TimeConfig {

  private static final Logger log = LoggerFactory.getLogger(TimeConfig.class);

  @Bean
  Clock clock(AndenProperties properties) {
    return clock(properties, Clock.system(properties.zoneId()));
  }

  static Clock clock(AndenProperties properties, Clock system) {
    if (properties.startTime() == null) {
      return system;
    }
    log.warn("Clock starts at {} instead of the current time", properties.startTime());
    return Clock.offset(system, Duration.between(system.instant(), properties.startTime()));
  }
}
