package dev.angelcorzo.nivo.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Core application bean wiring for shared infrastructure primitives such as the system {@link Clock}.
 */
@Configuration
public class AppConfig {
  /**
   * Exposes the default system-zone {@link Clock} so time-dependent domain components remain testable.
   *
   * @return system default-zone clock
   */
  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }
}
