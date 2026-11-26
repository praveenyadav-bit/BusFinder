package com.busfinder.busfinder;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.busfinder.busfinder.service.StopsService;
import com.busfinder.busfinder.service.StopsService.Stop;

@RestController
@RequestMapping("/api/stops")
public class StopsController {

    private final StopsService stopsService;

    public StopsController(StopsService stopsService) {
        this.stopsService = stopsService;
    }

    @GetMapping
    public List<Stop> getStops(
            @RequestParam(required = false) String name) {

        List<Stop> stops = stopsService.loadStops();

        if (name == null || name.isBlank()) {
            return stops;
        }

        return stops.stream()
                .filter(stop -> stop.stopName()
                        .toLowerCase()
                        .contains(name.toLowerCase()))
                .toList();
    }
}