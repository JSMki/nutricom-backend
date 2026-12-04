package com.example.nutricom.models;

import java.math.BigDecimal;

// Una receta recomendada para la familia del beneficiario que inició sesión
public record Recommendation(
        int idReceta,
        String nombreReceta,
        String descripcion,
        Integer tiempoPreparacion,
        Integer porciones,
        BigDecimal costoEstimado,
        BigDecimal costoPorPorcion,
        BigDecimal costoParaMiFamilia,
        boolean alcanzaParaMiFamilia,
        String ingredientes) {
}