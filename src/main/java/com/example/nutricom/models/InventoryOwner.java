package com.example.nutricom.models;

// El dueño de un inventario: un comercio o una organización.
// Siempre uno de los dos va en null (la base lo exige con ck_inventario_dueno).
public record InventoryOwner(Integer idComercio, Integer idOrganizacion) {
}