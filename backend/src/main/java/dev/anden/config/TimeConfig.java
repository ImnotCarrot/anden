package dev.anden.config;

import java.time.Clock;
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

  @Bean
  Clock clock(AndenProperties properties) {
    return Clock.system(properties.zoneId());
  }
}
