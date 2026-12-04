package com.example.nutricom.models;

// Una fila de categorias, con cuántos alimentos tiene
public record Category(
        int idCategoria,
        String nombreCategoria,
        String descripcion,
        String estado,
        int totalAlimentos) {
}
