package com.example.nutricom.dto;

import com.example.nutricom.models.Allergy;
import com.example.nutricom.models.PreferenceType;

import java.util.List;

public record BeneficiaryCatalogsResponse(List<PreferenceType> tiposPreferencia, List<Allergy> alergias) {
}
