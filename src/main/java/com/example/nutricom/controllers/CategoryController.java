package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateCategoryRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.models.Category;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    // Cualquier cuenta con sesión (el select de categorías del formulario de alimentos)
    @GetMapping
    public List<Category> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Category findById(@PathVariable int id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.ADMIN)
    public Category create(@Valid @RequestBody CreateCategoryRequest datos) {
        return service.create(datos);
    }

    @PutMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Category update(@PathVariable int id, @Valid @RequestBody CreateCategoryRequest datos) {
        return service.update(id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Mensaje delete(@PathVariable int id) {
        service.delete(id);
        return new Mensaje("La categoría " + id + " fue eliminada");
    }
}