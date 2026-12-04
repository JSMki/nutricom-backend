package com.example.nutricom.models;

import java.math.BigDecimal;

// Una fila de recetas, con cuántos ingredientes tiene y cuánto cuesta cada porción
public record Recipe(
        int idReceta,
        String nombreReceta,
        String descripcion,
        Integer tiempoPreparacion,
        Integer porciones,
        BigDecimal costoEstimado,
        BigDecimal costoPorPorcion,
        String propuesta,
        int totalIngredientes) {
}