package com.example.nutricom.models;

import java.math.BigDecimal;
import java.time.LocalDate;

// Una fila de donaciones, con el nombre del comercio y la organización que la recibió.
// idOrganizacion y nombreOrganizacion quedan en null mientras nadie la tenga asignada.
public record Donation(
        int idDonacion,
        int idComercio,
        String nombreComercial,
        LocalDate fechaDonacion,
        BigDecimal cantidadTotal,
        String estado,
        String observaciones,
        Integer idOrganizacion,
        String nombreOrganizacion) {
}
