package com.example.nutricom.models;

// Una fila de la tabla comercios
public record Commerce(
        int idComercio,
        int idUsuario,
        String nombreComercial,
        String razonSocial,
        String tipoComercio,
        String direccion,
        String colonia) {
}