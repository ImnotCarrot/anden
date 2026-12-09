package dev.anden.alerts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import dev.anden.gtfs.realtime.FeedKind;
import dev.anden.gtfs.realtime.FeedStatus;
import dev.anden.gtfs.realtime.RealtimeSnapshot;
import dev.anden.gtfs.realtime.RealtimeSnapshotUpdated;
import dev.anden.gtfs.realtime.ServiceAlert;
import dev.anden.gtfs.realtime.ServiceAlert.ActivePeriod;
import dev.anden.gtfs.statics.ScheduleCatalog;
import dev.anden.gtfs.statics.ScheduleCatalog.Route;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AlertServiceTest {

  static final Instant NOW = Instant.parse("2026-12-09T10:46:30Z");
  static final Instant FEED_AT = NOW.minusSeconds(20);

  private final ScheduleCatalog catalog = mock(ScheduleCatalog.class);
  private final AlertService service = new AlertService(catalog);

  @BeforeEach
  void schedule() {
    given(catalog.routes(null))
        .willReturn(
            List.of(
                new Route("10T0017C5", "10", "C5", "Móstoles - Humanes", 2, "FECA0A", "000000"),
                new Route("10T0018C5", "10", "C5", "Humanes - Móstoles", 2, "FECA0A", "000000"),
                new Route("10T0002C10", "10", "C10", "Villalba - Chamartín", 2, "B0C800", "000000"),
                new Route("10T0003C2", "10", "C2", "Guadalajara - Chamartín", 2, "00A03C", null)));
    given(catalog.stops(null))
        .willReturn(
            List.of(
                new ScheduleCatalog.Stop("18000", "Madrid-Atocha", 40.4, -3.69, 1, List.of("10")),
                new ScheduleCatalog.Stop("35009", "Zarzaquemada", 40.3, -3.7, 1, List.of("10"))));
  }

  static ServiceAlert alert(
      String id, Instant start, List<String> routeIds, List<String> stopIds, String text) {
    return new ServiceAlert(
        id, List.of(new ActivePeriod(start, null)), routeIds, stopIds, null, null, null, text);
  }

  static RealtimeSnapshot snapshot(List<ServiceAlert> alerts) {
    Map<FeedKind, FeedStatus> feeds = new EnumMap<>(FeedKind.class);
    for (FeedKind kind : FeedKind.values()) {
      feeds.put(kind, new FeedStatus(kind, FEED_AT, NOW, NOW, 0, null, alerts.size()));
    }
    return new RealtimeSnapshot(NOW, feeds, List.of(), Map.of(), alerts);
  }

  private void receive(ServiceAlert... alerts) {
    service.onSnapshot(new RealtimeSnapshotUpdated(snapshot(List.of(alerts))));
  }

  @Test
  void groupsRouteVariantsIntoLinesWithTheirColours() {
    receive(
        alert(
            "AVISO_531528",
            NOW.minusSeconds(3600),
            List.of("10T0017C5", "10T0018C5", "10T0002C10"),
            List.of(),
            "#MadC5 Debido a una avería en la infraestructura…"));

    AlertBoard board = service.current();

    assertThat(board.feedTimestamp()).isEqualTo(FEED_AT);
    ActiveAlert a = board.alerts().getFirst();
    assertThat(a.description()).isEqualTo("#MadC5 Debido a una avería en la infraestructura…");
    assertThat(a.nucleoIds()).containsExactly("10");
    // C5 before C10: shorter names first, as in /api/routes.
    assertThat(a.lines())
        .containsExactly(
            new ActiveAlert.Line("10", "C5", "FECA0A", "000000", List.of("10T0017C5", "10T0018C5")),
            new ActiveAlert.Line("10", "C10", "B0C800", "000000", List.of("10T0002C10")));
    assertThat(a.stops()).isEmpty();
  }

  @Test
  void resolvesStopsWithTheirNamesAndNucleos() {
    receive(alert("INFO_530712", NOW.minusSeconds(60), List.of(), List.of("35009", "99999"), "x"));

    ActiveAlert a = service.current().alerts().getFirst();

    assertThat(a.stops())
        .containsExactly(
            new ActiveAlert.Stop("35009", "Zarzaquemada", List.of("10")),
            new ActiveAlert.Stop("99999", null, List.of()));
    assertThat(a.nucleoIds()).containsExactly("10");
    assertThat(a.lines()).isEmpty();
  }

  @Test
  void namesRoutesMissingFromTheScheduleFromTheirId() {
    receive(
        alert(
            "AVISO_530583", NOW, List.of("51T0191R2", "51T0192R2", "not-a-route"), List.of(), "x"));

    ActiveAlert a = service.current().alerts().getFirst();

    assertThat(a.lines())
        .containsExactly(
            new ActiveAlert.Line("51", "R2", null, null, List.of("51T0191R2", "51T0192R2")));
    assertThat(a.nucleoIds()).containsExactly("51");
  }

  @Test
  void mergesCopiesOfTheSameNotice() {
    // Seen in the real feed on 2026-12-09: AVISO_526429 twice, with different routes.
    receive(
        alert("AVISO_526429", NOW, List.of("10T0017C5"), List.of(), "Sin servicio…"),
        alert("AVISO_526429", NOW, List.of("10T0018C5", "10T0002C10"), List.of("18000"), "Sin…"));

    assertThat(service.current().alerts())
        .singleElement()
        .satisfies(a -> {
          assertThat(a.description()).isEqualTo("Sin servicio…");
          assertThat(a.lines())
              .extracting(ActiveAlert.Line::name, ActiveAlert.Line::routeIds)
              .containsExactly(
                  tuple("C5", List.of("10T0017C5", "10T0018C5")),
                  tuple("C10", List.of("10T0002C10")));
          assertThat(a.stops()).extracting(ActiveAlert.Stop::id).containsExactly("18000");
        });
  }

  @Test
  void listsActiveNoticesNewestFirst() {
    receive(
        alert("OLD", NOW.minusSeconds(86_400), List.of("10T0003C2"), List.of(), "old"),
        alert("FUTURE", NOW.plusSeconds(3600), List.of("10T0003C2"), List.of(), "later"),
        alert("NEW", NOW.minusSeconds(60), List.of("10T0003C2"), List.of(), "new"),
        new ServiceAlert(
            "ENDED",
            List.of(new ActivePeriod(NOW.minusSeconds(7200), NOW.minusSeconds(3600))),
            List.of("10T0003C2"),
            List.of(),
            null,
            null,
            null,
            "ended"),
        new ServiceAlert(
            "ALWAYS", List.of(), List.of("10T0003C2"), List.of(), null, null, null, "always"));

    assertThat(service.current().alerts()).hasSize(5);
    assertThat(service.active(NOW, null, null, null))
        .extracting(ActiveAlert::id)
        .containsExactly("NEW", "OLD", "ALWAYS");
    assertThat(service.active(NOW.plusSeconds(7200), null, null, null))
        .extracting(ActiveAlert::id)
        .containsExactly("FUTURE", "NEW", "OLD", "ALWAYS");
  }

  @Test
  void filtersByNucleoStopAndRoute() {
    receive(
        alert("C5", NOW.minusSeconds(30), List.of("10T0017C5"), List.of(), "C5"),
        alert("ATOCHA", NOW.minusSeconds(20), List.of(), List.of("18000"), "Atocha"),
        alert("ZARZA", NOW.minusSeconds(10), List.of(), List.of("35009"), "Zarzaquemada"),
        alert("R2", NOW.minusSeconds(40), List.of("51T0191R2"), List.of(), "R2"));
    given(catalog.routeIdsAt("18000")).willReturn(Set.of("10T0017C5", "10T0003C2"));

    assertThat(service.active(NOW, "10", null, null))
        .extracting(ActiveAlert::id)
        .containsExactly("ZARZA", "ATOCHA", "C5");
    assertThat(service.active(NOW, "51", null, null))
        .extracting(ActiveAlert::id)
        .containsExactly("R2");
    // A station shows its own notices and those of the lines that call there.
    assertThat(service.active(NOW, null, "18000", null))
        .extracting(ActiveAlert::id)
        .containsExactly("ATOCHA", "C5");
    assertThat(service.active(NOW, null, null, "10T0017C5"))
        .extracting(ActiveAlert::id)
        .containsExactly("C5");
    assertThat(service.active(NOW, "51", "18000", null)).isEmpty();
  }

  @Test
  void keepsThePreviousNoticesWhenTheScheduleFails() {
    receive(alert("C5", NOW, List.of("10T0017C5"), List.of(), "C5"));
    given(catalog.routes(null)).willThrow(new IllegalStateException("db down"));

    receive(alert("OTHER", NOW, List.of(), List.of(), "other"));

    assertThat(service.current().alerts()).extracting(ActiveAlert::id).containsExactly("C5");
  }

  @Test
  void isEmptyBeforeTheFirstRead() {
    assertThat(service.current().feedTimestamp()).isNull();
    assertThat(service.active(NOW, null, null, null)).isEmpty();
  }
}
