package com.example.nutricom.controllers;

import com.example.nutricom.dto.CreateRecipeRequest;
import com.example.nutricom.dto.Mensaje;
import com.example.nutricom.dto.UsuarioToken;
import com.example.nutricom.models.Recipe;
import com.example.nutricom.models.RecipeIngredient;
import com.example.nutricom.models.Recommendation;
import com.example.nutricom.security.RequiereRol;
import com.example.nutricom.security.Roles;
import com.example.nutricom.services.RecipeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeService service;

    public RecipeController(RecipeService service) {
        this.service = service;
    }

    // Cualquier cuenta con sesión puede ver las recetas
    @GetMapping
    public List<Recipe> findAll() {
        return service.findAll();
    }

    // Recetas para mi familia; ?presupuesto=150 para ver solo las que alcanzan
    @GetMapping("/recommended")
    @RequiereRol(Roles.BENEFICIARIO)
    public List<Recommendation> recommend(@RequestAttribute("usuario") UsuarioToken usuario,
                                          @RequestParam(required = false) BigDecimal presupuesto) {
        return service.recommend(usuario.id(), presupuesto);
    }

    @GetMapping("/{id}")
    public Recipe findById(@PathVariable int id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/ingredients")
    public List<RecipeIngredient> findIngredients(@PathVariable int id) {
        return service.findIngredients(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiereRol(Roles.ADMIN)
    public Recipe create(@Valid @RequestBody CreateRecipeRequest datos) {
        return service.create(datos);
    }

    @PutMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Recipe update(@PathVariable int id, @Valid @RequestBody CreateRecipeRequest datos) {
        return service.update(id, datos);
    }

    @DeleteMapping("/{id}")
    @RequiereRol(Roles.ADMIN)
    public Mensaje delete(@PathVariable int id) {
        service.delete(id);
        return new Mensaje("La receta " + id + " fue eliminada");
    }
}