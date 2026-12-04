package com.example.nutricom.models;

public record Beneficiary(
        int idBeneficiario,
        Integer idUsuario,
        String nombre,
        String apellido,
        String apellidoMaterno,
        String telefono,
        String correo,
        int numeroIntegrantes,
        Integer idColonia,
        String colonia,
        String calle,
        String numero,
        String direccion,
        Integer idOrganizacion) {
}
