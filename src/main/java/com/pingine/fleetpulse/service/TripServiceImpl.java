package com.pingine.fleetpulse.service;

import com.pingine.fleetpulse.api.dto.TripResponse;
import com.pingine.fleetpulse.api.dto.VehicleResponse;
import com.pingine.fleetpulse.domain.Trip;
import com.pingine.fleetpulse.persistence.mongo.TelemetryRepository;
import com.pingine.fleetpulse.service.trip.TripDetector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TripServiceImpl implements TripService {

    private final TelemetryRepository telemetryRepository;
    private final TripDetector tripDetector;
    private final VehicleService vehicleService;

    @Override
    public TripResponse getLastTrip(String vehicleId) {
        List<Trip> trips = tripDetector.detect(telemetryRepository.findByVehicleIdOrderByTsAscIdAsc(vehicleId));
        if (trips.isEmpty()) {
            throw new TripNotFoundException(vehicleId);
        }

        Trip lastTrip = trips.get(trips.size() - 1);
        VehicleResponse vehicle = vehicleService.getById(vehicleId);
        return toResponse(lastTrip, vehicle);
    }

    private TripResponse toResponse(Trip trip, VehicleResponse vehicle) {
        List<TripResponse.PointDto> points = trip.getPoints().stream()
                .map(this::toPointDto)
                .collect(Collectors.toList());

        return TripResponse.builder()
                .vehicle(vehicle)
                .startedAt(trip.getStartedAt())
                .endedAt(trip.getEndedAt())
                .distanceKm(trip.getDistanceKm())
                .avgSpeedKph(trip.getAvgSpeedKph())
                .pointCount(points.size())
                .points(points)
                .build();
    }

    private TripResponse.PointDto toPointDto(Trip.TripPoint point) {
        return TripResponse.PointDto.builder()
                .ts(point.getTs())
                .lat(point.getLat())
                .lon(point.getLon())
                .speedKph(point.getSpeedKph())
                .build();
    }
}
