package com.example.nutricom.models;

import java.time.LocalDate;

public record Delivery(
        int idEntrega,
        int idSolicitud,
        int idOrganizacion,
        String nombreOrganizacion,
        int idBeneficiario,
        String nombreBeneficiario,
        LocalDate fechaEntrega,
        String responsable,
        String estado,
        String observaciones) {
}
