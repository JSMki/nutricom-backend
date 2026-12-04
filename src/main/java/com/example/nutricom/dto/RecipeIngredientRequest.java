package com.example.nutricom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// Un ingrediente de la receta: lleva cantidad (con unidad opcional) o un texto como "al gusto"
public record RecipeIngredientRequest(
        @NotNull(message = "Cada ingrediente necesita su idAlimento")
        @Positive(message = "El idAlimento debe ser mayor a 0")
        Integer idAlimento,

        @Positive(message = "La cantidad debe ser mayor a 0")
        BigDecimal cantidad,

        @Size(max = 100, message = "La cantidad en texto no puede pasar de 100 caracteres")
        String cantidadTexto,

        // Opcional: si no la mandan, se usa la unidad del alimento
        @Positive(message = "El idUnidad debe ser mayor a 0")
        Integer idUnidad) {
}