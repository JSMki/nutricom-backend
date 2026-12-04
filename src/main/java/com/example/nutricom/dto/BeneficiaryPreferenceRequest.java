package com.example.nutricom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record BeneficiaryPreferenceRequest(
        @NotNull(message = "El tipo de preferencia es obligatorio")
        @Positive(message = "El tipo de preferencia debe ser válido")
        Integer idTipoPreferencia,

        @Size(max = 200, message = "La descripción no puede pasar de 200 caracteres")
        String descripcion,

        @Size(max = 300, message = "Las observaciones no pueden pasar de 300 caracteres")
        String observaciones) {
}
