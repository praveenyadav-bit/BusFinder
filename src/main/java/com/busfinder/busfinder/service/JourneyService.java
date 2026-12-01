package com.busfinder.busfinder.service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;

@Service
public class JourneyService {

    public record Stop(
            String stopId,
            String stopName,
            int stopSequence,
            String arrivalTime,
            String departureTime,
            boolean boardingStop,
            boolean destinationStop
    ) {}

    public record Journey(
            String routeNumber,
            String routeName,
            String tripName,
            String from,
            String to,
            String departureTime,
            String arrivalTime,
            List<Stop> stops
    ) {}

    private record Trip(
            String routeId,
            String serviceId,
            String tripName
    ) {}

    private record Route(
            String number,
            String name
    ) {}

    private record CalendarEntry(
            LocalDate start,
            LocalDate end,
            String[] days
    ) {}

    private record StopTime(
            String stopId,
            int sequence,
            String departure,
            String arrival
    ) {}

    public List<Journey> search(String from, String to, String date) {

        LocalDate travelDate = LocalDate.parse(date);

        String fromLower = from.toLowerCase(Locale.ROOT).trim();
        String toLower = to.toLowerCase(Locale.ROOT).trim();

        Map<String, String> stops = loadStops();
        Map<String, Trip> trips = loadTrips();
        Map<String, Route> routes = loadRoutes();
        Map<String, CalendarEntry> calendars = loadCalendar();

        // Store trips that contain the starting location.
        Map<String, List<StopTime>> startingTrips = new HashMap<>();

        // First pass: Find trips that operate on the selected date
        // and contain the starting location.
        readStopTimes(line -> {

            String[] c = csv(line);

            if (c.length < 5) {
                return;
            }

            String tripId = c[0];

            Trip trip = trips.get(tripId);

            if (trip == null ||
                    !operates(trip.serviceId(), travelDate, calendars)) {
                return;
            }

            String stopId = c[2];
            String stopName = stops.get(stopId);

            if (stopName == null ||
                    !stopName.toLowerCase(Locale.ROOT).contains(fromLower)) {
                return;
            }

            StopTime stopTime = new StopTime(
                    stopId,
                    Integer.parseInt(c[1]),
                    c[3],
                    c[4]
            );

            startingTrips.computeIfAbsent(tripId, k -> new ArrayList<>())
                    .add(stopTime);
        });

        // Store every stop belonging to the trips found above.
        Map<String, List<StopTime>> completeTripStops = new HashMap<>();

        // Second pass: Collect all stops for those trips.
        readStopTimes(line -> {

            String[] c = csv(line);

            if (c.length < 5) {
                return;
            }

            String tripId = c[0];

            if (!startingTrips.containsKey(tripId)) {
                return;
            }

            StopTime stopTime = new StopTime(
                    c[2],
                    Integer.parseInt(c[1]),
                    c[3],
                    c[4]
            );

            completeTripStops.computeIfAbsent(tripId, k -> new ArrayList<>())
                    .add(stopTime);
        });

        List<Journey> results = new ArrayList<>();

        // Find journeys that go from the starting location
        // to the destination location.
        for (String tripId : startingTrips.keySet()) {

            List<StopTime> startingStops = startingTrips.get(tripId);

            List<StopTime> allStops = completeTripStops.get(tripId);

            if (allStops == null) {
                continue;
            }

            Trip trip = trips.get(tripId);

            if (trip == null) {
                continue;
            }

            Route route = routes.get(trip.routeId());

            if (route == null) {
                continue;
            }

            allStops.sort(Comparator.comparingInt(StopTime::sequence));

            // Find all destination stops in this trip.
            for (StopTime destination : allStops) {

                String destinationName = stops.get(destination.stopId());

                if (destinationName == null ||
                        !destinationName.toLowerCase(Locale.ROOT)
                                .contains(toLower)) {
                    continue;
                }

                // Match destination with the correct starting stop.
                for (StopTime start : startingStops) {

                    if (destination.sequence() <= start.sequence()) {
                        continue;
                    }

                    String startName = stops.get(start.stopId());

                    if (startName == null) {
                        continue;
                    }

                    // Build the complete ordered stop list.
                    List<Stop> journeyStops = new ArrayList<>();

                    for (StopTime stopTime : allStops) {

                        String stopName = stops.get(stopTime.stopId());

                        if (stopName == null) {
                            continue;
                        }

                        journeyStops.add(new Stop(
                                stopTime.stopId(),
                                stopName,
                                stopTime.sequence(),
                                stopTime.arrival(),
                                stopTime.departure(),
                                stopTime.sequence() == start.sequence(),
                                stopTime.sequence() == destination.sequence()
                        ));
                    }

                    // Add the journey result.
                    results.add(new Journey(
                            route.number(),
                            route.name(),
                            trip.tripName(),
                            startName,
                            destinationName,
                            start.departure(),
                            destination.arrival(),
                            journeyStops
                    ));
                }
            }
        }

        // Sort journeys by departure time.
        results.sort(
                Comparator.comparing(Journey::departureTime)
        );

        return results;
    }

    private boolean operates(
            String serviceId,
            LocalDate date,
            Map<String, CalendarEntry> calendars
    ) {

        CalendarEntry calendar = calendars.get(serviceId);

        if (calendar == null ||
                date.isBefore(calendar.start()) ||
                date.isAfter(calendar.end())) {
            return false;
        }

        int day = date.getDayOfWeek().getValue();

        return calendar.days()[day - 1].equals("1");
    }

    private Map<String, String> loadStops() {

        Map<String, String> map = new HashMap<>();

        readFile("stops.txt", line -> {

            String[] c = csv(line);

            if (c.length >= 2) {
                map.put(c[0], c[1]);
            }
        });

        return map;
    }

    private Map<String, Trip> loadTrips() {

        Map<String, Trip> map = new HashMap<>();

        readFile("trips.txt", line -> {

            String[] c = csv(line);

            if (c.length >= 5) {
                map.put(
                        c[1],
                        new Trip(c[0], c[2], c[4])
                );
            }
        });

        return map;
    }

    private Map<String, Route> loadRoutes() {

        Map<String, Route> map = new HashMap<>();

        readFile("routes.txt", line -> {

            String[] c = csv(line);

            if (c.length >= 3) {
                map.put(
                        c[0],
                        new Route(c[1], c[2])
                );
            }
        });

        return map;
    }

    private Map<String, CalendarEntry> loadCalendar() {

        Map<String, CalendarEntry> map = new HashMap<>();

        readFile("calendar.txt", line -> {

            String[] c = csv(line);

            if (c.length >= 10) {

                String[] days = Arrays.copyOfRange(c, 3, 10);

                map.put(
                        c[0],
                        new CalendarEntry(
                                LocalDate.parse(
                                        c[1],
                                        DateTimeFormatter.BASIC_ISO_DATE
                                ),
                                LocalDate.parse(
                                        c[2],
                                        DateTimeFormatter.BASIC_ISO_DATE
                                ),
                                days
                        )
                );
            }
        });

        return map;
    }

    private void readStopTimes(Consumer<String> action) {

        readFile("stop_times.txt", action);
    }

    private void readFile(
            String filename,
            Consumer<String> action
    ) {

        InputStream input = getClass()
                .getResourceAsStream("/gtfs/" + filename);

        if (input == null) {
            throw new RuntimeException(filename + " not found");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        input,
                        StandardCharsets.UTF_8
                ))) {

            // Skip CSV header.
            reader.readLine();

            String line;

            while ((line = reader.readLine()) != null) {
                action.accept(line);
            }

        } catch (Exception e) {

            throw new RuntimeException(
                    "Error reading " + filename,
                    e
            );
        }
    }

    private String[] csv(String line) {

        List<String> values = new ArrayList<>();

        StringBuilder value = new StringBuilder();

        boolean quoted = false;

        for (char c : line.toCharArray()) {

            if (c == '"') {

                quoted = !quoted;

            } else if (c == ',' && !quoted) {

                values.add(value.toString());

                value.setLength(0);

            } else {

                value.append(c);
            }
        }

        values.add(value.toString());

        return values.toArray(new String[0]);
    }
}