package com.example.nutricom.models;

// Una fila de unidades_medida (kg, l, pza...)
public record Unit(
        int idUnidad,
        String nombreUnidad,
        String abreviatura) {
}