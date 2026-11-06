package com.gymflow.api.controller;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/entrenador")
public class EntrenadorController {
    @GetMapping("/panel")
    public Map<String,String> panel() { return Map.of("mensaje", "Area entrenador disponible"); }
}
