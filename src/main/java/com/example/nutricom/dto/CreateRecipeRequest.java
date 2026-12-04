package com.example.nutricom.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

// Lo que manda el admin para crear o editar una receta con sus ingredientes
public record CreateRecipeRequest(
        @NotBlank(message = "El nombre de la receta es obligatorio")
        @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres")
        String nombreReceta,

        @Size(max = 300, message = "La descripción no puede pasar de 300 caracteres")
        String descripcion,

        @Positive(message = "El tiempo de preparación debe ser mayor a 0")
        Integer tiempoPreparacion,

        @Positive(message = "Las porciones deben ser mayores a 0")
        Integer porciones,

        @PositiveOrZero(message = "El costo no puede ser negativo")
        BigDecimal costoEstimado,

        @Size(max = 500, message = "La propuesta no puede pasar de 500 caracteres")
        String propuesta,

        @NotEmpty(message = "La receta debe tener al menos un ingrediente")
        @Valid
        List<RecipeIngredientRequest> ingredientes) {
}