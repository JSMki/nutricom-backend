package com.example.nutricom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record ReplaceBeneficiaryAllergiesRequest(
        @NotNull(message = "La lista de alergias es obligatoria")
        List<@NotNull @Positive(message = "Cada alergia debe tener un identificador válido") Integer> alergias) {
}
