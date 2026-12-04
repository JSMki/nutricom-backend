package com.example.nutricom.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateRequestRequest(
        LocalDate fechaSolicitud,

        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 250, message = "El motivo no puede pasar de 250 caracteres")
        String motivo,

        @Positive(message = "El número de integrantes debe ser mayor que cero")
        Integer numeroIntegrantes,

        @Size(max = 50, message = "La prioridad no puede pasar de 50 caracteres")
        String prioridad,

        @NotEmpty(message = "La solicitud debe incluir al menos un alimento")
        @Valid
        List<RequestFoodItem> alimentos) {
}