package com.example.nutricom.models;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

public record User(
        int idUsuario,
        String nombreUsuario,
        String correo,
        @JsonIgnore String contrasenaHash,
        String telefono,
        LocalDateTime fechaRegistro,
        String estado,
        String rol) {
}
