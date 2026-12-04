package com.example.nutricom.services;

import com.example.nutricom.dto.CreateFoodRequest;
import com.example.nutricom.models.Food;
import com.example.nutricom.models.Unit;
import com.example.nutricom.repositories.CategoryRepository;
import com.example.nutricom.repositories.FoodRepository;
import com.example.nutricom.repositories.UnitRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FoodService {

    private static final String ACTIVO = "activo";

    private final FoodRepository repository;
    private final CategoryRepository categories;
    private final UnitRepository units;

    public FoodService(FoodRepository repository, CategoryRepository categories, UnitRepository units) {
        this.repository = repository;
        this.categories = categories;
        this.units = units;
    }

    // Con ?idCategoria= filtra por categoría; con ?estado= por estado
    public List<Food> findAll(String estado, Integer idCategoria) {
        if (idCategoria != null) {
            if (categories.buscarPorId(idCategoria).isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La categoría " + idCategoria + " no existe");
            }
            return repository.listarPorCategoria(idCategoria);
        }
        if (estado == null || estado.isBlank()) {
            return repository.listarTodos();
        }
        return repository.listarPorEstado(estado);
    }

    public Food findById(int id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El alimento " + id + " no existe"));
    }

    public Food create(CreateFoodRequest datos) {
        validarCatalogos(datos);
        String estado = datos.estado() == null ? ACTIVO : datos.estado();
        return repository.crear(datos, estado);
    }

    public Food update(int id, CreateFoodRequest datos) {
        Food actual = findById(id);
        validarCatalogos(datos);
        // Si no mandan estado, se queda el que tenía
        String estado = datos.estado() == null ? actual.estado() : datos.estado();
        repository.actualizar(id, datos, estado);
        return findById(id);
    }

    public void delete(int id) {
        findById(id); // 404 si no existe
        try {
            repository.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            // Llave foránea: el alimento ya está en donaciones, recetas, inventarios o solicitudes
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar un alimento que ya se usa; puedes marcarlo como inactivo");
        }
    }

    public List<Unit> findUnits() {
        return units.listarTodas();
    }

    // La categoría y la unidad vienen en el body, así que si no existen es un 400
    private void validarCatalogos(CreateFoodRequest datos) {
        if (categories.buscarPorId(datos.idCategoria()).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La categoría " + datos.idCategoria() + " no existe");
        }
        if (units.buscarPorId(datos.idUnidad()).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La unidad de medida " + datos.idUnidad() + " no existe");
        }
    }
}