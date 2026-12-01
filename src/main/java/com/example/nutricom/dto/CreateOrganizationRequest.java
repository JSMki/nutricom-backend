package com.example.nutricom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Lo que manda el cliente para crear o editar una organización.
// No lleva id, id_usuario ni estado: esos los pone el servidor.
public record CreateOrganizationRequest(
        @NotBlank(message = "El nombre de la organización es obligatorio")
        @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres")
        String nombreOrganizacion,

        @Size(max = 60, message = "El tipo no puede pasar de 60 caracteres")
        String tipoOrganizacion,

        @Size(max = 100, message = "El responsable no puede pasar de 100 caracteres")
        String responsable,

        @Size(max = 200, message = "La dirección no puede pasar de 200 caracteres")
        String direccion) {
}