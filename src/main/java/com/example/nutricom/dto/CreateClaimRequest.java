package com.example.nutricom.dto;

import jakarta.validation.constraints.Size;

// Lo que manda la organización al reclamar una donación (el body es opcional)
public record CreateClaimRequest(
        @Size(max = 250, message = "Las observaciones no pueden pasar de 250 caracteres")
        String observaciones) {
}
