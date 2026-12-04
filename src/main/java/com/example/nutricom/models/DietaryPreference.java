package com.example.nutricom.models;

public record DietaryPreference(
        int idPreferencia,
        Integer idTipoPreferencia,
        String tipoPreferencia,
        String descripcion,
        String observaciones) {
}
