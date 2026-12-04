package com.example.nutricom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Lo que manda el admin para crear o editar una categoría
public record CreateCategoryRequest(
        @NotBlank(message = "El nombre de la categoría es obligatorio")
        @Size(max = 60, message = "El nombre no puede pasar de 60 caracteres")
        String nombreCategoria,

        @Size(max = 150, message = "La descripción no puede pasar de 150 caracteres")
        String descripcion,

        @Pattern(regexp = "activo|inactivo", message = "El estado debe ser activo o inactivo")
        String estado) {
}
