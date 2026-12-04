package com.example.nutricom.services;

import com.example.nutricom.dto.CreateRecipeRequest;
import com.example.nutricom.dto.RecipeIngredientRequest;
import com.example.nutricom.models.Recipe;
import com.example.nutricom.models.RecipeIngredient;
import com.example.nutricom.models.Recommendation;
import com.example.nutricom.repositories.RecipeRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class RecipeService {

    private final RecipeRepository repository;
    private final BeneficiaryService beneficiaries;

    public RecipeService(RecipeRepository repository, BeneficiaryService beneficiaries) {
        this.repository = repository;
        this.beneficiaries = beneficiaries;
    }

    public List<Recipe> findAll() {
        return repository.listarTodas();
    }

    public Recipe findById(int id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La receta " + id + " no existe"));
    }

    public List<RecipeIngredient> findIngredients(int id) {
        findById(id); // 404 si no existe
        return repository.listarIngredientes(id);
    }

    // @Transactional: la receta y sus ingredientes se guardan juntos;
    // si un ingrediente falla, no queda una receta a medias
    @Transactional
    public Recipe create(CreateRecipeRequest datos) {
        validarIngredientes(datos);
        int id = repository.crear(datos);
        guardarIngredientes(id, datos);
        return findById(id);
    }

    @Transactional
    public Recipe update(int id, CreateRecipeRequest datos) {
        findById(id);
        validarIngredientes(datos);
        repository.actualizar(id, datos);
        repository.borrarIngredientes(id);
        guardarIngredientes(id, datos);
        return findById(id);
    }

    @Transactional
    public void delete(int id) {
        findById(id);
        repository.borrarIngredientes(id); // primero la tabla hija
        repository.eliminar(id);
    }

    // Recetas ordenadas por lo que le costaría a la familia del beneficiario;
    // con presupuesto, solo las que alcanzan
    public List<Recommendation> recommend(int idUsuario, BigDecimal presupuesto) {
        int integrantes = beneficiaries.buscarMio(idUsuario).numeroIntegrantes();
        if (presupuesto == null) {
            return repository.recomendadas(integrantes);
        }
        if (presupuesto.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El presupuesto debe ser mayor a 0");
        }
        return repository.recomendadasConPresupuesto(integrantes, presupuesto);
    }

    // Cada ingrediente lleva cantidad o un texto ("al gusto"); la base también lo exige
    private void validarIngredientes(CreateRecipeRequest datos) {
        for (RecipeIngredientRequest item : datos.ingredientes()) {
            boolean sinTexto = item.cantidadTexto() == null || item.cantidadTexto().isBlank();
            if (item.cantidad() == null && sinTexto) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Cada ingrediente necesita una cantidad o un texto como \"al gusto\"");
            }
        }
    }

    private void guardarIngredientes(int idReceta, CreateRecipeRequest datos) {
        try {
            for (RecipeIngredientRequest item : datos.ingredientes()) {
                repository.agregarIngrediente(idReceta, item);
            }
        } catch (DataIntegrityViolationException e) {
            // Llave foránea (alimento o unidad que no existe) o llave primaria (alimento repetido)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Revisa los ingredientes: algún alimento o unidad no existe, o hay un alimento repetido");
        }
    }
}