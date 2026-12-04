package com.example.nutricom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

// Lo que manda el comercio u organización para crear o editar un inventario.
// No lleva cantidad: la cantidad disponible es la suma de sus lotes.
public record CreateInventoryRequest(
        @NotNull(message = "El alimento es obligatorio")
        @Positive(message = "El idAlimento debe ser mayor a 0")
        Integer idAlimento,

        @Pattern(regexp = "disponible|por agotarse|agotado",
                message = "El estado debe ser disponible, por agotarse o agotado")
        String estado) {
}