package com.example.nutricom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CambiarEstadoRequest(
        @NotBlank(message = "El estado es obligatorio")
        @Pattern(regexp = "activo|rechazado", message = "El estado solo puede ser activo o rechazado")
        String estado) {
}
