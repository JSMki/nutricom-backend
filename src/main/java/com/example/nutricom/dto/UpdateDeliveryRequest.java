package com.example.nutricom.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateDeliveryRequest(
        LocalDate fechaEntrega,

        @Size(max = 100, message = "El responsable no puede pasar de 100 caracteres")
        String responsable,

        @Size(max = 250, message = "Las observaciones no pueden pasar de 250 caracteres")
        String observaciones) {
}
