package com.example.nutricom.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
        String nombreUsuario,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        @Size(max = 120, message = "El correo no puede pasar de 120 caracteres")
        String correo,

        @Pattern(regexp = "(?s)^$|^.{6,72}$",
                message = "La contraseña debe tener entre 6 y 72 caracteres")
        String password,

        @Size(max = 20, message = "El teléfono no puede pasar de 20 caracteres")
        String telefono,

        @NotBlank(message = "El estado es obligatorio")
        @Size(max = 20, message = "El estado no puede pasar de 20 caracteres")
        String estado,

        @Size(max = 40, message = "El rol no puede pasar de 40 caracteres")
        String rol
) {}
