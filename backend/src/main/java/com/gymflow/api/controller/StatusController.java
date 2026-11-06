package com.gymflow.api.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class StatusController {

    @GetMapping("/status")
    public Map<String, String> status() {
        return Map.of("application", "GymFlow API", "status", "running", "stage", "02");
    }
}
