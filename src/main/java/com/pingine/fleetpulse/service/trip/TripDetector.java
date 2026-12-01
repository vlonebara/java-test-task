package com.pingine.fleetpulse.service.trip;

import com.pingine.fleetpulse.domain.Trip;
import com.pingine.fleetpulse.persistence.mongo.TelemetryPoint;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Splits a stream of telemetry points for one vehicle into completed trips.
 * A trip starts on ignition=true and ends on the next ignition=false.
 * Points are processed in chronological order. For duplicate timestamps, the first point is kept.
 */
@Component
public class TripDetector {

    public List<Trip> detect(List<TelemetryPoint> points) {
        List<TelemetryPoint> sortedPoints = new ArrayList<>(points);
        sortedPoints.sort(Comparator.comparing(TelemetryPoint::getTs));

        List<Trip> trips = new ArrayList<>();
        List<TelemetryPoint> tripPoints = new ArrayList<>();
        LocalDateTime previousTimestamp = null;
        for (TelemetryPoint point : sortedPoints) {
            LocalDateTime timestamp = point.getTs();
            if (timestamp.equals(previousTimestamp)) {
                continue;
            }
            previousTimestamp = timestamp;

            if (tripPoints.isEmpty() && !point.isIgnition()) {
                continue;
            }
            tripPoints.add(point);
            if (!point.isIgnition()) {
                trips.add(toTrip(tripPoints));
                tripPoints.clear();
            }
        }
        return trips;
    }

    private Trip toTrip(List<TelemetryPoint> points) {
        List<Trip.TripPoint> route = new ArrayList<>(points.size());
        double distanceKm = 0.0;
        TelemetryPoint previousPoint = null;
        for (TelemetryPoint point : points) {
            route.add(toTripPoint(point));
            if (previousPoint != null) {
                distanceKm += GeoDistance.haversineKm(
                        previousPoint.getLat(), previousPoint.getLon(), point.getLat(), point.getLon());
            }
            previousPoint = point;
        }

        Instant startedAt = route.get(0).getTs();
        Instant endedAt = route.get(route.size() - 1).getTs();
        Duration duration = Duration.between(startedAt, endedAt);
        double durationHours = (duration.getSeconds() + duration.getNano() / 1_000_000_000.0) / 3600.0;

        return Trip.builder()
                .vehicleId(points.get(0).getVehicleId())
                .startedAt(startedAt)
                .endedAt(endedAt)
                .distanceKm(distanceKm)
                .avgSpeedKph(distanceKm / durationHours)
                .points(List.copyOf(route))
                .build();
    }

    private Trip.TripPoint toTripPoint(TelemetryPoint point) {
        return Trip.TripPoint.builder()
                .ts(point.getTs().toInstant(ZoneOffset.UTC))
                .lat(point.getLat())
                .lon(point.getLon())
                .speedKph(point.getSpeed())
                .build();
    }
}
