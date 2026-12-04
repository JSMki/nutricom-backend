package com.example.nutricom.controllers;

import com.example.nutricom.models.Unit;
import com.example.nutricom.services.FoodService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Catálogo de solo lectura para el select de unidades del formulario de alimentos
@RestController
@RequestMapping("/api/units")
public class UnitController {

    private final FoodService service;

    public UnitController(FoodService service) {
        this.service = service;
    }

    @GetMapping
    public List<Unit> findAll() {
        return service.findUnits();
    }
}