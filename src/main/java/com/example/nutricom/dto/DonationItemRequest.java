package com.example.nutricom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

// Un alimento dentro de la donación (una fila de detalle_donaciones)
public record DonationItemRequest(
        @NotNull(message = "Cada alimento necesita su idAlimento")
        @Positive(message = "El idAlimento debe ser mayor a 0")
        Integer idAlimento,

        @NotNull(message = "Cada alimento necesita una cantidad")
        @Positive(message = "La cantidad debe ser mayor a 0")
        BigDecimal cantidad,

        LocalDate fechaCaducidad,
        LocalDate fechaConsumoPref) {
}
