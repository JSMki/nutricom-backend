package com.example.nutricom.services;

import com.example.nutricom.dto.CreateCategoryRequest;
import com.example.nutricom.models.Category;
import com.example.nutricom.repositories.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {

    private static final String ACTIVO = "activo";

    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<Category> findAll() {
        return repository.listarTodas();
    }

    public Category findById(int id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La categoría " + id + " no existe"));
    }

    public Category create(CreateCategoryRequest datos) {
        String estado = datos.estado() == null ? ACTIVO : datos.estado();
        try {
            return repository.crear(datos, estado);
        } catch (DataIntegrityViolationException e) {
            throw nombreRepetido(datos);
        }
    }

    public Category update(int id, CreateCategoryRequest datos) {
        Category actual = findById(id);
        String estado = datos.estado() == null ? actual.estado() : datos.estado();
        try {
            repository.actualizar(id, datos, estado);
        } catch (DataIntegrityViolationException e) {
            throw nombreRepetido(datos);
        }
        return findById(id);
    }

    public void delete(int id) {
        findById(id); // 404 si no existe
        try {
            repository.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            // Llave foránea: hay alimentos en esta categoría
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar una categoría que tiene alimentos");
        }
    }

    // nombre_categoria es UNIQUE en la base
    private ResponseStatusException nombreRepetido(CreateCategoryRequest datos) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "Ya existe una categoría llamada " + datos.nombreCategoria());
    }
}