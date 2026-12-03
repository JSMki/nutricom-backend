package com.example.nutricom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Lo que manda el cliente para crear o editar su comercio.
// No lleva id ni id_usuario: el servidor los pone (el usuario sale del token).
public record CreateCommerceRequest(
        @NotBlank(message = "El nombre comercial es obligatorio")
        @Size(max = 120, message = "El nombre comercial no puede pasar de 120 caracteres")
        String nombreComercial,

        @Size(max = 150, message = "La razón social no puede pasar de 150 caracteres")
        String razonSocial,

        @Size(max = 60, message = "El tipo de comercio no puede pasar de 60 caracteres")
        String tipoComercio,

        @Size(max = 200, message = "La dirección no puede pasar de 200 caracteres")
        String direccion,

        @Size(max = 100, message = "La colonia no puede pasar de 100 caracteres")
        String colonia) {
}