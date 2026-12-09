package dev.anden;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AndenApplicationTests {

  @Autowired MockMvcTester mvc;

  @Test
  void contextLoads() {}

  @Test
  void healthReportsTheRealtimeFeeds() {
    // Polling is off in tests: the feeds are UNKNOWN and do not pull the overall status down.
    assertThat(mvc.get().uri("/actuator/health"))
        .hasStatusOk()
        .bodyJson()
        .isLenientlyEqualTo(
            """
            {"status": "UP",
             "components": {"realtime": {"status": "UNKNOWN", "details": {"polling": false}}}}
            """);
  }

  @Test
  void exposesTheFeedMetrics() {
    assertThat(mvc.get().uri("/actuator/metrics/anden.realtime.feed.age")).hasStatusOk();
    assertThat(mvc.get().uri("/actuator/metrics/anden.gtfs.import.failures")).hasStatusOk();
  }
}
