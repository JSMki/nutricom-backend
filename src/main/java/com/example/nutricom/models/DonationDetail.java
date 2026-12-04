package com.example.nutricom.models;

import java.math.BigDecimal;
import java.time.LocalDate;

// Una fila de detalle_donaciones: qué alimento y cuánto incluye la donación
public record DonationDetail(
        int idDonacion,
        int idAlimento,
        String nombreAlimento,
        BigDecimal cantidad,
        LocalDate fechaRecepcion,
        LocalDate fechaCaducidad,
        LocalDate fechaConsumoPref) {
}
