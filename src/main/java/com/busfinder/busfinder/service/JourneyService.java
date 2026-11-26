package com.busfinder.busfinder.service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

import org.springframework.stereotype.Service;

@Service
public class JourneyService {

    public record Journey(
            String routeNumber,
            String routeName,
            String tripName,
            String from,
            String to,
            String departureTime,
            String arrivalTime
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

    public List<Journey> search(
            String from,
            String to,
            String date
    ) {

        LocalDate travelDate = LocalDate.parse(date);

        Map<String, String> stops = loadStops();
        Map<String, Trip> trips = loadTrips();
        Map<String, Route> routes = loadRoutes();
        Map<String, CalendarEntry> calendars = loadCalendar();

        Map<String, List<StopTime>> times = loadStopTimes();

        List<Journey> results = new ArrayList<>();

        String fromLower = from.toLowerCase();
        String toLower = to.toLowerCase();

        for (Map.Entry<String, List<StopTime>> entry : times.entrySet()) {

            String tripId = entry.getKey();
            Trip trip = trips.get(tripId);

            if (trip == null || !operates(trip.serviceId(), travelDate, calendars)) {
                continue;
            }

            List<StopTime> tripStops = entry.getValue();

            for (StopTime start : tripStops) {

                String startName = stops.get(start.stopId());

                if (startName == null ||
                        !startName.toLowerCase().contains(fromLower)) {
                    continue;
                }

                for (StopTime end : tripStops) {

                    String endName = stops.get(end.stopId());

                    if (endName == null ||
                            !endName.toLowerCase().contains(toLower) ||
                            end.sequence() <= start.sequence()) {
                        continue;
                    }

                    Route route = routes.get(trip.routeId());

                    if (route != null) {
                        results.add(new Journey(
                                route.number(),
                                route.name(),
                                trip.tripName(),
                                startName,
                                endName,
                                start.departure(),
                                end.arrival()
                        ));
                    }
                }
            }
        }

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
            map.put(c[0], c[1]);
        });

        return map;
    }

    private Map<String, Trip> loadTrips() {

        Map<String, Trip> map = new HashMap<>();

        readFile("trips.txt", line -> {
            String[] c = csv(line);
            map.put(c[1], new Trip(c[0], c[2], c[4]));
        });

        return map;
    }

    private Map<String, Route> loadRoutes() {

        Map<String, Route> map = new HashMap<>();

        readFile("routes.txt", line -> {
            String[] c = csv(line);
            map.put(c[0], new Route(c[1], c[2]));
        });

        return map;
    }

    private Map<String, CalendarEntry> loadCalendar() {

        Map<String, CalendarEntry> map = new HashMap<>();

        readFile("calendar.txt", line -> {
            String[] c = csv(line);

            String[] days = Arrays.copyOfRange(c, 3, 10);

            map.put(c[0], new CalendarEntry(
                    LocalDate.parse(c[1],
                            java.time.format.DateTimeFormatter.BASIC_ISO_DATE),
                    LocalDate.parse(c[2],
                            java.time.format.DateTimeFormatter.BASIC_ISO_DATE),
                    days
            ));
        });

        return map;
    }

    private Map<String, List<StopTime>> loadStopTimes() {

        Map<String, List<StopTime>> map = new HashMap<>();

        readFile("stop_times.txt", line -> {
            String[] c = csv(line);

            map.computeIfAbsent(c[0], k -> new ArrayList<>())
                    .add(new StopTime(
                            c[2],
                            Integer.parseInt(c[1]),
                            c[3],
                            c[4]
                    ));
        });

        return map;
    }

    private void readFile(String filename, java.util.function.Consumer<String> action) {

        InputStream input = getClass()
                .getResourceAsStream("/gtfs/" + filename);

        if (input == null) {
            throw new RuntimeException(filename + " not found");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {

            reader.readLine();

            String line;

            while ((line = reader.readLine()) != null) {
                action.accept(line);
            }

        } catch (Exception e) {
            throw new RuntimeException("Error reading " + filename, e);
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