package com.busfinder.busfinder;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/buses")
public class BusController {

    @GetMapping
    public List<Bus> searchBuses(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam String date) {

        return List.of(
            new Bus(1, "Orange Travels", "AC Sleeper",
                    from, to, "09:00 PM", "06:00 AM", 850, date),

            new Bus(2, "VRL Travels", "Non-AC Sleeper",
                    from, to, "08:30 PM", "05:30 AM", 650, date),

            new Bus(3, "Kaveri Travels", "AC Seater",
                    from, to, "10:00 PM", "07:00 AM", 750, date),

            new Bus(4, "SRS Travels", "AC Sleeper",
                    from, to, "09:30 PM", "06:30 AM", 950, date)
        );
    }
}