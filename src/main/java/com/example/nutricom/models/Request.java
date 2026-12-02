package com.example.nutricom.models;

import java.time.LocalDate;

public record Request(
        int idSolicitud,
        LocalDate fechaSolicitud,
        String motivo,
        int numeroIntegrantes,
        String prioridad,
        String estado) {
}
