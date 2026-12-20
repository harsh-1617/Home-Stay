package com.campusnest.controller;

import com.campusnest.dto.ConfigResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ConfigController {

    private final String cityName;
    private final boolean mockData;

    public ConfigController(
            @Value("${app.city-name}") String cityName,
            @Value("${app.mock-data}") boolean mockData) {
        this.cityName = cityName;
        this.mockData = mockData;
    }

    @GetMapping("/config")
    public ConfigResponse config() {
        return new ConfigResponse(cityName, mockData);
    }
}
