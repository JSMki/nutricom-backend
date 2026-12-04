package com.example.nutricom.models;

import java.math.BigDecimal;

// Una fila de receta_ingredientes: qué alimento lleva y cuánto
// (una cantidad con su unidad, o un texto como "al gusto")
public record RecipeIngredient(
        int idReceta,
        int idAlimento,
        String nombreAlimento,
        BigDecimal cantidad,
        String cantidadTexto,
        int idUnidad,
        String unidad) {
}