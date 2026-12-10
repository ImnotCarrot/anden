package dev.anden.gtfs.realtime;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeEvent;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate.ScheduleRelationship;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts GTFS-Realtime messages into the module's records. Entities without the fields anden
 * needs (a trip id, a position) are skipped rather than failing the whole feed. Identifiers are
 * trimmed: Renfe pads them with spaces in the static feed and might do so here too.
 */
final class FeedMapper {

  private static final String LANGUAGE = "es";

  private FeedMapper() {}

  static Instant feedTimestamp(FeedMessage message) {
    return message.getHeader().hasTimestamp() ? epoch(message.getHeader().getTimestamp()) : null;
  }

  static List<VehiclePosition> vehicles(FeedMessage message) {
    List<VehiclePosition> vehicles = new ArrayList<>(message.getEntityCount());
    for (FeedEntity entity : message.getEntityList()) {
      if (entity.getIsDeleted() || !entity.hasVehicle()) {
        continue;
      }
      var vp = entity.getVehicle();
      String tripId = vp.hasTrip() ? text(vp.getTrip().getTripId()) : null;
      if (tripId == null || !vp.hasPosition()) {
        continue;
      }
      vehicles.add(
          new VehiclePosition(
              tripId,
              vp.hasVehicle() ? text(vp.getVehicle().getId()) : null,
              vp.hasVehicle() ? text(vp.getVehicle().getLabel()) : null,
              vp.getPosition().getLatitude(),
              vp.getPosition().getLongitude(),
              status(vp),
              text(vp.getStopId()),
              vp.hasTimestamp() ? epoch(vp.getTimestamp()) : null));
    }
    return vehicles;
  }

  /**
   * Renfe does not use {@code IN_TRANSIT_TO} as the spec says ("on the way to the stop"): it sends
   * it with the stop the train has just left, after {@code STOPPED_AT} the same stop (see
   * docs/DATA_SOURCES.md). Without a status the train is taken as not having reached the stop.
   */
  private static VehiclePosition.VehicleStatus status(
      com.google.transit.realtime.GtfsRealtime.VehiclePosition vp) {
    if (!vp.hasCurrentStatus()) {
      return VehiclePosition.VehicleStatus.INCOMING_AT;
    }
    return switch (vp.getCurrentStatus()) {
      case INCOMING_AT -> VehiclePosition.VehicleStatus.INCOMING_AT;
      case STOPPED_AT -> VehiclePosition.VehicleStatus.STOPPED_AT;
      case IN_TRANSIT_TO -> VehiclePosition.VehicleStatus.DEPARTED_FROM;
    };
  }

  static Map<String, TripUpdate> tripUpdates(FeedMessage message) {
    Map<String, TripUpdate> updates = new HashMap<>();
    for (FeedEntity entity : message.getEntityList()) {
      if (entity.getIsDeleted() || !entity.hasTripUpdate()) {
        continue;
      }
      var tu = entity.getTripUpdate();
      String tripId = text(tu.getTrip().getTripId());
      if (tripId == null) {
        continue;
      }
      List<TripUpdate.StopTimeUpdate> stops = new ArrayList<>(tu.getStopTimeUpdateCount());
      for (var stu : tu.getStopTimeUpdateList()) {
        stops.add(
            new TripUpdate.StopTimeUpdate(
                text(stu.getStopId()),
                stu.hasStopSequence() ? stu.getStopSequence() : null,
                stu.hasArrival() ? delay(stu.getArrival()) : null,
                stu.hasArrival() ? time(stu.getArrival()) : null,
                stu.hasDeparture() ? delay(stu.getDeparture()) : null,
                stu.hasDeparture() ? time(stu.getDeparture()) : null,
                stu.getScheduleRelationship() == ScheduleRelationship.SKIPPED));
      }
      updates.put(
          tripId,
          new TripUpdate(
              tripId,
              tu.getTrip().getScheduleRelationship()
                  == TripDescriptor.ScheduleRelationship.CANCELED,
              tu.hasDelay() ? tu.getDelay() : null,
              stops,
              tu.hasTimestamp() ? epoch(tu.getTimestamp()) : null));
    }
    return updates;
  }

  static List<ServiceAlert> alerts(FeedMessage message) {
    List<ServiceAlert> alerts = new ArrayList<>(message.getEntityCount());
    for (FeedEntity entity : message.getEntityList()) {
      if (entity.getIsDeleted() || !entity.hasAlert()) {
        continue;
      }
      Alert alert = entity.getAlert();
      List<ServiceAlert.ActivePeriod> periods = new ArrayList<>();
      for (TimeRange range : alert.getActivePeriodList()) {
        periods.add(
            new ServiceAlert.ActivePeriod(
                range.hasStart() ? epoch(range.getStart()) : null,
                range.hasEnd() ? epoch(range.getEnd()) : null));
      }
      List<String> routeIds = new ArrayList<>();
      List<String> stopIds = new ArrayList<>();
      for (EntitySelector selector : alert.getInformedEntityList()) {
        String routeId = text(selector.getRouteId());
        if (routeId != null && !routeIds.contains(routeId)) {
          routeIds.add(routeId);
        }
        String stopId = text(selector.getStopId());
        if (stopId != null && !stopIds.contains(stopId)) {
          stopIds.add(stopId);
        }
      }
      alerts.add(
          new ServiceAlert(
              text(entity.getId()),
              periods,
              routeIds,
              stopIds,
              alert.hasCause() ? alert.getCause().name() : null,
              alert.hasEffect() ? alert.getEffect().name() : null,
              alert.hasHeaderText() ? translation(alert.getHeaderText()) : null,
              alert.hasDescriptionText() ? translation(alert.getDescriptionText()) : null));
    }
    return alerts;
  }

  /** The Spanish translation, or the first one if none is tagged as Spanish. */
  private static String translation(TranslatedString string) {
    String first = null;
    for (var translation : string.getTranslationList()) {
      String value = text(translation.getText());
      if (value == null) {
        continue;
      }
      if (LANGUAGE.equalsIgnoreCase(translation.getLanguage())) {
        return value;
      }
      if (first == null) {
        first = value;
      }
    }
    return first;
  }

  private static Integer delay(StopTimeEvent event) {
    return event.hasDelay() ? event.getDelay() : null;
  }

  private static Instant time(StopTimeEvent event) {
    return event.hasTime() ? epoch(event.getTime()) : null;
  }

  private static Instant epoch(long seconds) {
    return Instant.ofEpochSecond(seconds);
  }

  private static String text(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.strip();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
