package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateFoodRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.models.Food;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.FoodService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/foods")
public class FoodController {

    private final FoodService service;

    public FoodController(FoodService service) {
        this.service = service;
    }

    // Todos los roles lo usan para sus select; ?estado=activo o ?idCategoria=3 para filtrar
    @GetMapping
    public List<Food> findAll(@RequestParam(required = false) String estado,
                              @RequestParam(required = false) Integer idCategoria) {
        return service.findAll(estado, idCategoria);
    }

    @GetMapping("/{id}")
    public Food findById(@PathVariable int id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.ADMIN)
    public Food create(@Valid @RequestBody CreateFoodRequest datos) {
        return service.create(datos);
    }

    @PutMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Food update(@PathVariable int id, @Valid @RequestBody CreateFoodRequest datos) {
        return service.update(id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Mensaje delete(@PathVariable int id) {
        service.delete(id);
        return new Mensaje("El alimento " + id + " fue eliminado");
    }
}