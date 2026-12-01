package com.pingine.fleetpulse.service;

public class TripNotFoundException extends RuntimeException {

    public TripNotFoundException(String vehicleId) {
        super("No completed trip found for vehicle: " + vehicleId);
    }
}
