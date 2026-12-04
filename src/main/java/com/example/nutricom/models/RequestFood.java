package com.example.nutricom.models;

import java.math.BigDecimal;

public record RequestFood(
        int idAlimento,
        String nombreAlimento,
        String unidad,
        BigDecimal cantidad) {
}
