package com.example.nutricom.models;

// Una fila de la tabla organizaciones
public record Organization(
        int idOrganizacion,
        int idUsuario,
        String nombreOrganizacion,
        String tipoOrganizacion,
        String responsable,
        String direccion,
        String estado) {
}