package com.example.nutricom.models;

public record Food(
        int idAlimento,
        String nombreAlimento,
        String descripcion,
        String unidadMedida,
        double caloriasPorPorcion,
        double proteinas,
        double carbohidratos,
        double grasas,
        String estado) {
}
