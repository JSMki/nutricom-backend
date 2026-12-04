package com.example.nutricom.models;

import java.time.LocalDate;
import java.util.List;

public record Request(
        int idSolicitud,
        int idBeneficiario,
        String nombreBeneficiario,
        LocalDate fechaSolicitud,
        String motivo,
        Integer numeroIntegrantes,
        String prioridad,
        String estado,
        Integer idOrganizacion,
        Integer idEntrega,
        List<RequestFood> alimentos) {
}
