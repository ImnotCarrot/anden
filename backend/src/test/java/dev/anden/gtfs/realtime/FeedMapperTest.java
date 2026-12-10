package dev.anden.gtfs.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedHeader;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import com.google.transit.realtime.GtfsRealtime.Position;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition.VehicleStopStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FeedMapperTest {

  // Counts in the recorded fixtures.
  private static final int EXPECTED_VEHICLES = 414;
  private static final int EXPECTED_TRIP_UPDATES = 415;
  private static final int EXPECTED_CANCELED = 4;
  private static final int EXPECTED_ALERTS = 71;

  @Test
  void readsTheHeaderTimestamp() {
    assertThat(FeedMapper.feedTimestamp(Fixtures.message(FeedKind.VEHICLE_POSITIONS)))
        .isEqualTo(Fixtures.VEHICLES_AT);
  }

  @Test
  void mapsVehiclePositions() {
    List<VehiclePosition> vehicles =
        FeedMapper.vehicles(Fixtures.message(FeedKind.VEHICLE_POSITIONS));

    assertThat(vehicles).hasSize(EXPECTED_VEHICLES);
    assertThat(vehicles).allSatisfy(v -> assertThat(v.tripId()).isNotBlank());
    assertThat(vehicles)
        .first()
        .satisfies(v -> {
          assertThat(v.tripId()).isEqualTo("3040L23112C3");
          assertThat(v.vehicleId()).isEqualTo("23112");
          assertThat(v.label()).isEqualTo("C3-23112");
          assertThat(v.latitude()).isEqualTo(37.932602, within());
          assertThat(v.longitude()).isEqualTo(-5.7043595, within());
          assertThat(v.status()).isEqualTo(VehiclePosition.VehicleStatus.INCOMING_AT);
          assertThat(v.stopId()).isEqualTo("40113");
          assertThat(v.timestamp()).isEqualTo(Instant.parse("2026-12-07T17:03:41Z"));
        });
  }

  @Test
  void mapsDelaysAndCancellations() {
    Map<String, TripUpdate> updates =
        FeedMapper.tripUpdates(Fixtures.message(FeedKind.TRIP_UPDATES));

    assertThat(updates).hasSize(EXPECTED_TRIP_UPDATES);
    assertThat(updates.values()).filteredOn(TripUpdate::canceled).hasSize(EXPECTED_CANCELED);
    assertThat(updates.values())
        .filteredOn(TripUpdate::canceled)
        .allSatisfy(u -> assertThat(u.stops()).isEmpty());

    TripUpdate onTime = updates.get("3040L23565C1");
    assertThat(onTime.canceled()).isFalse();
    assertThat(onTime.delaySeconds()).isZero();
    assertThat(onTime.stops())
        .singleElement()
        .satisfies(s -> {
          assertThat(s.stopId()).isEqualTo("51112");
          assertThat(s.arrivalDelay()).isZero();
          assertThat(s.arrivalTime()).isEqualTo(Instant.ofEpochSecond(1796665200L));
          assertThat(s.departureTime()).isNull();
          assertThat(s.skipped()).isFalse();
        });
  }

  @Test
  void mapsAlertsWithTheirSpanishText() {
    List<ServiceAlert> alerts = FeedMapper.alerts(Fixtures.message(FeedKind.ALERTS));

    assertThat(alerts).hasSize(EXPECTED_ALERTS);
    ServiceAlert first = alerts.getFirst();
    assertThat(first.id()).isEqualTo("AVISO_531290");
    assertThat(first.routeIds()).containsExactly("10T0015C4b", "10T0016C4b");
    assertThat(first.stopIds()).isEmpty();
    assertThat(first.description())
        .startsWith("#MadC4b Debido a un reajuste del servicio. Próximo");
    assertThat(first.activePeriods())
        .containsExactly(
            new ServiceAlert.ActivePeriod(Instant.parse("2026-12-07T17:00:00Z"), null));
    assertThat(first.isActiveAt(Fixtures.ALERTS_AT)).isTrue();
    assertThat(first.isActiveAt(Instant.parse("2026-12-07T16:59:59Z"))).isFalse();

    assertThat(alerts)
        .filteredOn(a -> a.id().equals("INFO_530339"))
        .singleElement()
        .satisfies(a -> {
          assertThat(a.stopIds()).containsExactly("50700");
          assertThat(a.routeIds()).isEmpty();
        });
    assertThat(alerts)
        .filteredOn(a -> a.effect() != null)
        .extracting(ServiceAlert::effect)
        .containsExactly("MODIFIED_SERVICE");
  }

  @Test
  void skipsEntitiesWithoutTripOrPositionAndTrimsIds() {
    FeedMessage message =
        FeedMessage.newBuilder()
            .setHeader(FeedHeader.newBuilder().setGtfsRealtimeVersion("2.0"))
            .addEntity(FeedEntity.newBuilder().setId("no-trip").setVehicle(vehicle(null)))
            .addEntity(
                FeedEntity.newBuilder()
                    .setId("no-position")
                    .setVehicle(
                        com.google.transit.realtime.GtfsRealtime.VehiclePosition.newBuilder()
                            .setTrip(TripDescriptor.newBuilder().setTripId("T1"))))
            .addEntity(FeedEntity.newBuilder().setId("ok").setVehicle(vehicle("  T2  ")))
            .build();

    assertThat(FeedMapper.vehicles(message))
        .singleElement()
        .satisfies(v -> {
          assertThat(v.tripId()).isEqualTo("T2");
          assertThat(v.status()).isEqualTo(VehiclePosition.VehicleStatus.INCOMING_AT);
          assertThat(v.stopId()).isNull();
          assertThat(v.timestamp()).isNull();
        });
    assertThat(FeedMapper.feedTimestamp(message)).isNull();
  }

  @Test
  void readsRenfesInTransitToAsDepartedFrom() {
    // Renfe sends STOPPED_AT X, then IN_TRANSIT_TO X once the train has left X.
    FeedMessage message =
        FeedMessage.newBuilder()
            .setHeader(FeedHeader.newBuilder().setGtfsRealtimeVersion("2.0"))
            .addEntity(entity("a", VehicleStopStatus.INCOMING_AT))
            .addEntity(entity("b", VehicleStopStatus.STOPPED_AT))
            .addEntity(entity("c", VehicleStopStatus.IN_TRANSIT_TO))
            .build();

    assertThat(FeedMapper.vehicles(message))
        .extracting(VehiclePosition::status)
        .containsExactly(
            VehiclePosition.VehicleStatus.INCOMING_AT,
            VehiclePosition.VehicleStatus.STOPPED_AT,
            VehiclePosition.VehicleStatus.DEPARTED_FROM);
  }

  private static FeedEntity.Builder entity(String tripId, VehicleStopStatus status) {
    return FeedEntity.newBuilder()
        .setId(tripId)
        .setVehicle(vehicle(tripId).setStopId("18000").setCurrentStatus(status));
  }

  private static com.google.transit.realtime.GtfsRealtime.VehiclePosition.Builder vehicle(
      String tripId) {
    var builder =
        com.google.transit.realtime.GtfsRealtime.VehiclePosition.newBuilder()
            .setPosition(Position.newBuilder().setLatitude(40f).setLongitude(-3f));
    if (tripId != null) {
      builder.setTrip(TripDescriptor.newBuilder().setTripId(tripId));
    }
    return builder;
  }

  private static org.assertj.core.data.Offset<Double> within() {
    return org.assertj.core.data.Offset.offset(1e-5);
  }
}
