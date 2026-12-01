package com.pingine.fleetpulse.api;

import com.pingine.fleetpulse.api.dto.TripResponse;
import com.pingine.fleetpulse.api.dto.VehicleResponse;
import com.pingine.fleetpulse.service.TripNotFoundException;
import com.pingine.fleetpulse.service.TripService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TripController.class)
class TripControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TripService tripService;

    @Test
    void returnsLastTrip() throws Exception {
        Instant startedAt = Instant.parse("2026-04-27T10:00:00Z");
        Instant endedAt = Instant.parse("2026-04-27T10:30:00Z");
        VehicleResponse vehicle = VehicleResponse.builder()
                .id("v1")
                .model("MAN TGX")
                .vin("TESTVIN0000000099")
                .driverName("Driver One")
                .build();
        List<TripResponse.PointDto> points = List.of(
                TripResponse.PointDto.builder().ts(startedAt).lat(52.57).lon(13.50).speedKph(0.0).build(),
                TripResponse.PointDto.builder().ts(endedAt).lat(52.63).lon(13.60).speedKph(0.0).build());
        when(tripService.getLastTrip("v1")).thenReturn(TripResponse.builder()
                .vehicle(vehicle)
                .startedAt(startedAt)
                .endedAt(endedAt)
                .distanceKm(9.5)
                .avgSpeedKph(19.0)
                .pointCount(points.size())
                .points(points)
                .build());

        mockMvc.perform(get("/api/v1/vehicles/{vehicleId}/last-trip", "v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle.id").value("v1"))
                .andExpect(jsonPath("$.vehicle.model").value("MAN TGX"))
                .andExpect(jsonPath("$.vehicle.vin").value("TESTVIN0000000099"))
                .andExpect(jsonPath("$.vehicle.driverName").value("Driver One"))
                .andExpect(jsonPath("$.startedAt").value(startedAt.toString()))
                .andExpect(jsonPath("$.endedAt").value(endedAt.toString()))
                .andExpect(jsonPath("$.distanceKm").value(9.5))
                .andExpect(jsonPath("$.avgSpeedKph").value(19.0))
                .andExpect(jsonPath("$.pointCount").value(2))
                .andExpect(jsonPath("$.points.length()").value(2))
                .andExpect(jsonPath("$.points[1].ts").value(endedAt.toString()));
    }

    @Test
    void returnsNotFoundWhenThereIsNoCompletedTrip() throws Exception {
        when(tripService.getLastTrip("v1")).thenThrow(new TripNotFoundException("v1"));

        mockMvc.perform(get("/api/v1/vehicles/{vehicleId}/last-trip", "v1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("No completed trip found for vehicle: v1"));
    }
}
