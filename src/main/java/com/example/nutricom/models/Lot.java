package com.example.nutricom.models;

import java.math.BigDecimal;
import java.time.LocalDate;

// Una fila de lotes, con su alimento y su aviso de caducidad
public record Lot(
        int idLote,
        int idInventario,
        int idAlimento,
        String nombreAlimento,
        String abreviatura,
        String numeroLote,
        BigDecimal cantidadInicial,
        BigDecimal cantidadActual,
        LocalDate fechaRecepcion,
        LocalDate fechaCaducidad,
        LocalDate fechaConsumoPref,
        Integer diasParaCaducar,
        String aviso) {
}