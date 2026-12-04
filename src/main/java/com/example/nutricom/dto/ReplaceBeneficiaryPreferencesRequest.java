package com.example.nutricom.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReplaceBeneficiaryPreferencesRequest(
        @NotNull(message = "La lista de preferencias es obligatoria")
        List<@Valid BeneficiaryPreferenceRequest> preferencias) {
}
