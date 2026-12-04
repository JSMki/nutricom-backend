package com.example.nutricom.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// Lo que manda el comercio para crear o editar una donación.
// No lleva idComercio (sale del token), ni fecha, estado o total (los pone el servidor).
public record CreateDonationRequest(
        @Size(max = 250, message = "Las observaciones no pueden pasar de 250 caracteres")
        String observaciones,

        @NotEmpty(message = "La donación debe incluir al menos un alimento")
        @Valid
        List<DonationItemRequest> detalles) {
}