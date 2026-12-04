package com.example.nutricom.models;

import java.time.LocalDateTime;

// Una fila de reclamos_donaciones: una organización pidiendo una donación
public record DonationClaim(
        int idReclamo,
        int idDonacion,
        int idOrganizacion,
        String nombreOrganizacion,
        LocalDateTime fechaReclamo,
        String estado,
        String observaciones) {
}
