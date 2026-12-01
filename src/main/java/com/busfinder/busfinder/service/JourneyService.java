package com.busfinder.busfinder.service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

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

    private record Route(String number, String name) {}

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

    private record Metadata(
            Map<String, String> stops,
            Map<String, Route> routes,
            Map<String, CalendarEntry> calendars
    ) {}

    private volatile Metadata metadata;

    private Metadata getMetadata() {
        if (metadata == null) {
            synchronized (this) {
                if (metadata == null) {
                    metadata = new Metadata(
                            loadStops(),
                            loadRoutes(),
                            loadCalendar()
                    );
                }
            }
        }
        return metadata;
    }

    public List<Journey> search(String from, String to, String date) {

        LocalDate travelDate = LocalDate.parse(date);

        String fromLower = from.toLowerCase(Locale.ROOT).trim();
        String toLower = to.toLowerCase(Locale.ROOT).trim();

        if (fromLower.isEmpty() || toLower.isEmpty()) {
            return Collections.emptyList();
        }

        Metadata data = getMetadata();

        Map<String, String> stops = data.stops();
        Map<String, Route> routes = data.routes();

        Map<String, Trip> activeTrips =
                loadActiveTrips(travelDate, data.calendars());

        if (activeTrips.isEmpty()) {
            return Collections.emptyList();
        }

        List<Journey> results = new ArrayList<>();

        final String[] currentTripId = {null};
        final List<StopTime> currentStops = new ArrayList<>();

        readFile("stop_times.txt", line -> {

            String[] c = csv(line);

            if (c.length < 5) {
                return;
            }

            String tripId = c[0];

            if (currentTripId[0] != null &&
                    !currentTripId[0].equals(tripId)) {

                processTrip(
                        currentTripId[0],
                        currentStops,
                        activeTrips,
                        stops,
                        routes,
                        fromLower,
                        toLower,
                        results
                );

                currentStops.clear();
            }

            currentTripId[0] = tripId;

            if (!activeTrips.containsKey(tripId)) {
                return;
            }

            try {
                currentStops.add(new StopTime(
                        c[2],
                        Integer.parseInt(c[1]),
                        c[3],
                        c[4]
                ));
            } catch (NumberFormatException ignored) {
            }
        });

        if (currentTripId[0] != null && !currentStops.isEmpty()) {
            processTrip(
                    currentTripId[0],
                    currentStops,
                    activeTrips,
                    stops,
                    routes,
                    fromLower,
                    toLower,
                    results
            );
        }

        results.sort(
                Comparator.comparing(Journey::departureTime)
        );

        return results;
    }

    private void processTrip(
            String tripId,
            List<StopTime> tripStops,
            Map<String, Trip> activeTrips,
            Map<String, String> stops,
            Map<String, Route> routes,
            String fromLower,
            String toLower,
            List<Journey> results
    ) {

        Trip trip = activeTrips.get(tripId);

        if (trip == null || tripStops.isEmpty()) {
            return;
        }

        Route route = routes.get(trip.routeId());

        if (route == null) {
            return;
        }

        tripStops.sort(
                Comparator.comparingInt(StopTime::sequence)
        );

        List<Integer> startingIndexes = new ArrayList<>();
        List<Integer> destinationIndexes = new ArrayList<>();

        for (int i = 0; i < tripStops.size(); i++) {

            StopTime stopTime = tripStops.get(i);

            String stopName = stops.get(stopTime.stopId());

            if (stopName == null) {
                continue;
            }

            String lowerName = stopName.toLowerCase(Locale.ROOT);

            // Ignore everything after "Twd" (Towards).
            int twdIndex = lowerName.indexOf(" twd ");

            if (twdIndex >= 0) {
                lowerName = lowerName.substring(0, twdIndex).trim();
            }

            if (lowerName.contains(fromLower)) {
                startingIndexes.add(i);
            }

            if (lowerName.contains(toLower)) {
                destinationIndexes.add(i);
            }
        }

        if (startingIndexes.isEmpty() ||
                destinationIndexes.isEmpty()) {
            return;
        }

        List<Stop> completeStops = new ArrayList<>(tripStops.size());

        for (StopTime stopTime : tripStops) {

            String stopName = stops.get(stopTime.stopId());

            if (stopName == null) {
                continue;
            }

            completeStops.add(new Stop(
                    stopTime.stopId(),
                    stopName,
                    stopTime.sequence(),
                    stopTime.arrival(),
                    stopTime.departure(),
                    false,
                    false
            ));
        }

        for (int startIndex : startingIndexes) {

            StopTime start = tripStops.get(startIndex);
            String startName = stops.get(start.stopId());

            for (int destinationIndex : destinationIndexes) {

                StopTime destination = tripStops.get(destinationIndex);

                if (destination.sequence() <= start.sequence()) {
                    continue;
                }

                String destinationName =
                        stops.get(destination.stopId());

                if (destinationName == null) {
                    continue;
                }

                List<Stop> journeyStops =
                        new ArrayList<>(completeStops.size());

                for (Stop stop : completeStops) {

                    journeyStops.add(new Stop(
                            stop.stopId(),
                            stop.stopName(),
                            stop.stopSequence(),
                            stop.arrivalTime(),
                            stop.departureTime(),
                            stop.stopSequence() == start.sequence(),
                            stop.stopSequence() == destination.sequence()
                    ));
                }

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

    private Map<String, Trip> loadActiveTrips(
            LocalDate date,
            Map<String, CalendarEntry> calendars
    ) {

        Map<String, Trip> map = new HashMap<>();

        readFile("trips.txt", line -> {

            String[] c = csv(line);

            if (c.length < 5) {
                return;
            }

            CalendarEntry calendar = calendars.get(c[2]);

            if (calendar == null ||
                    date.isBefore(calendar.start()) ||
                    date.isAfter(calendar.end())) {
                return;
            }

            int day = date.getDayOfWeek().getValue();

            if (!calendar.days()[day - 1].equals("1")) {
                return;
            }

            map.put(
                    c[1],
                    new Trip(c[0], c[2], c[4])
            );
        });

        return map;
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

    private void readFile(
            String filename,
            java.util.function.Consumer<String> action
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
                ),
                65536
        )) {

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

        int start = 0;
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {

            char ch = line.charAt(i);

            if (ch == '"') {
                quoted = !quoted;
            } else if (ch == ',' && !quoted) {

                values.add(cleanCsvValue(line.substring(start, i)));
                start = i + 1;
            }
        }

        values.add(cleanCsvValue(line.substring(start)));

        return values.toArray(new String[0]);
    }

    private String cleanCsvValue(String value) {

        value = value.trim();

        if (value.length() >= 2 &&
                value.startsWith("\"") &&
                value.endsWith("\"")) {

            value = value.substring(1, value.length() - 1);
            value = value.replace("\"\"", "\"");
        }

        return value;
    }
}