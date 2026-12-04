package com.example.nutricom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// Lo que manda el admin para crear o editar un alimento
public record CreateFoodRequest(
        @NotBlank(message = "El nombre del alimento es obligatorio")
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
        String nombreAlimento,

        @Size(max = 200, message = "La descripción no puede pasar de 200 caracteres")
        String descripcion,

        @NotNull(message = "La categoría es obligatoria")
        @Positive(message = "El idCategoria debe ser mayor a 0")
        Integer idCategoria,

        @NotNull(message = "La unidad de medida es obligatoria")
        @Positive(message = "El idUnidad debe ser mayor a 0")
        Integer idUnidad,

        @PositiveOrZero(message = "Las calorías no pueden ser negativas")
        BigDecimal caloriasPorcion,

        @PositiveOrZero(message = "Las proteínas no pueden ser negativas")
        BigDecimal proteinas,

        @PositiveOrZero(message = "Los carbohidratos no pueden ser negativos")
        BigDecimal carbohidratos,

        @PositiveOrZero(message = "Las grasas no pueden ser negativas")
        BigDecimal grasas,

        @Pattern(regexp = "activo|inactivo", message = "El estado debe ser activo o inactivo")
        String estado) {
}