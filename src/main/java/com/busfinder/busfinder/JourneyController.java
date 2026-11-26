package com.busfinder.busfinder;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.busfinder.busfinder.service.JourneyService;
import com.busfinder.busfinder.service.JourneyService.Journey;

@RestController
@RequestMapping("/api/journeys")
public class JourneyController {

    private final JourneyService journeyService;

    public JourneyController(JourneyService journeyService) {
        this.journeyService = journeyService;
    }

    @GetMapping("/search")
    public List<Journey> searchJourneys(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam String date) {

        return journeyService.search(from, to, date);
    }
}