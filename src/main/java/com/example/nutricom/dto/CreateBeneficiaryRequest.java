package com.example.nutricom.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateBeneficiaryRequest(
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
        String nombre,

        @Size(max = 80, message = "El apellido no puede pasar de 80 caracteres")
        String apellido,

        @Size(max = 80, message = "El apellido materno no puede pasar de 80 caracteres")
        String apellidoMaterno,

        @Size(max = 20, message = "El teléfono no puede pasar de 20 caracteres")
        String telefono,

        @Email(message = "El correo no es válido")
        @Size(max = 120, message = "El correo no puede pasar de 120 caracteres")
        String correo,

        @NotNull(message = "El número de integrantes es obligatorio")
        @Positive(message = "El número de integrantes debe ser mayor que cero")
        Integer numeroIntegrantes,

        Integer idColonia,

        @Size(max = 100, message = "La colonia no puede pasar de 100 caracteres")
        String colonia,

        @Size(max = 100, message = "La calle no puede pasar de 100 caracteres")
        String calle,

        @Size(max = 15, message = "El número no puede pasar de 15 caracteres")
        String numero,

        @Size(max = 200, message = "La dirección no puede pasar de 200 caracteres")
        String direccion) {
}
