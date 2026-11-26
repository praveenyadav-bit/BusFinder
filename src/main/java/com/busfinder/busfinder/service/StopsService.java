package com.busfinder.busfinder.service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class StopsService {

    public record Stop(
            String stopId,
            String stopName,
            String zoneId,
            double latitude,
            double longitude
    ) {}

    public List<Stop> loadStops() {

        List<Stop> stops = new ArrayList<>();

        InputStream input = getClass()
                .getResourceAsStream("/gtfs/stops.txt");

        if (input == null) {
            throw new RuntimeException("TGSRTC stops.txt file not found!");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {

            String line;
            reader.readLine(); // Skip header

            while ((line = reader.readLine()) != null) {

                List<String> columns = parseCsvLine(line);

                stops.add(new Stop(
                        columns.get(0),
                        columns.get(1),
                        columns.get(2),
                        Double.parseDouble(columns.get(3)),
                        Double.parseDouble(columns.get(4))
                ));
            }

        } catch (Exception e) {
            throw new RuntimeException("Unable to load TGSRTC stops", e);
        }

        return stops;
    }

    private List<String> parseCsvLine(String line) {

        List<String> columns = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char c = line.charAt(i);

            if (c == '"') {
                insideQuotes = !insideQuotes;
            } else if (c == ',' && !insideQuotes) {
                columns.add(value.toString());
                value.setLength(0);
            } else {
                value.append(c);
            }
        }

        columns.add(value.toString());
        return columns;
    }
}