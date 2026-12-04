package com.example.nutricom.models;

import java.math.BigDecimal;

// Una fila de alimentos, con el nombre de su categoría y su unidad de medida
public record Food(
        int idAlimento,
        String nombreAlimento,
        String descripcion,
        int idCategoria,
        String nombreCategoria,
        int idUnidad,
        String nombreUnidad,
        String abreviatura,
        BigDecimal caloriasPorcion,
        BigDecimal proteinas,
        BigDecimal carbohidratos,
        BigDecimal grasas,
        String estado) {
}