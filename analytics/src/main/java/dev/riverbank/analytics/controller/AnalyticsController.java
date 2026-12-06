package dev.riverbank.analytics.controller;

import com.fasterxml.jackson.databind.JsonNode;
import dev.riverbank.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService service;

    @GetMapping
    public JsonNode report() throws Exception {
        return service.report();
    }
}
