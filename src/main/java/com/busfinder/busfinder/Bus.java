package com.busfinder.busfinder;

public record Bus(
    int id,
    String operator,
    String busType,
    String from,
    String to,
    String departureTime,
    String arrivalTime,
    double price,
    String travelDate
) {
}
