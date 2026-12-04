package com.example.nutricom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

// Lo que manda el comercio u organización para registrar o editar un lote
public record CreateLotRequest(
        @NotNull(message = "El inventario es obligatorio")
        @Positive(message = "El idInventario debe ser mayor a 0")
        Integer idInventario,

        // Opcional: si no lo mandan, el servidor lo genera (L-001, L-002...)
        @Size(max = 50, message = "El número de lote no puede pasar de 50 caracteres")
        String numeroLote,

        @NotNull(message = "La cantidad inicial es obligatoria")
        @Positive(message = "La cantidad inicial debe ser mayor a 0")
        BigDecimal cantidadInicial,

        // Opcional: si no la mandan, es igual a la inicial
        @PositiveOrZero(message = "La cantidad actual no puede ser negativa")
        BigDecimal cantidadActual,

        LocalDate fechaRecepcion,
        LocalDate fechaCaducidad,
        LocalDate fechaConsumoPref) {
}