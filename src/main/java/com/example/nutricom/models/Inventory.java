package com.example.nutricom.models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Una fila de inventarios: cuánto hay de un alimento, sumando sus lotes
public record Inventory(
        int idInventario,
        Integer idComercio,
        Integer idOrganizacion,
        int idAlimento,
        String nombreAlimento,
        String abreviatura,
        BigDecimal cantidadDisponible,
        int totalLotes,
        LocalDate proximaCaducidad,
        LocalDateTime fechaActualizacion,
        String estado) {
}